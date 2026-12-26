package com.attendance.service;

import com.attendance.client.AiServiceClient;
import com.attendance.dto.ai.AiExtractResponse;
import com.attendance.dto.ai.MatchResult;
import com.attendance.dto.attendance.AttendanceLogResponse;
import com.attendance.entity.AttendanceAction;
import com.attendance.entity.AttendanceLogEntity;
import com.attendance.entity.FaceEmbeddingEntity;
import com.attendance.entity.UserEntity;
import com.attendance.exception.AppException;
import com.attendance.exception.ErrorCode;
import com.attendance.repository.AttendanceLogRepository;
import com.attendance.repository.FaceEmbeddingRepository;
import com.attendance.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Service
public class FaceAttendanceService {

    private final AiServiceClient aiServiceClient;
    private final FaceSimilarityService faceSimilarityService;
    private final UserRepository userRepository;
    private final FaceEmbeddingRepository faceEmbeddingRepository;
    private final AttendanceLogRepository attendanceLogRepository;
    private final TransactionTemplate transactionTemplate;
    private final long cooldownSeconds;

    public FaceAttendanceService(
            AiServiceClient aiServiceClient,
            FaceSimilarityService faceSimilarityService,
            UserRepository userRepository,
            FaceEmbeddingRepository faceEmbeddingRepository,
            AttendanceLogRepository attendanceLogRepository,
            TransactionTemplate transactionTemplate,
            @Value("${app.attendance.cooldown-seconds:300}") long cooldownSeconds
    ) {
        this.aiServiceClient = aiServiceClient;
        this.faceSimilarityService = faceSimilarityService;
        this.userRepository = userRepository;
        this.faceEmbeddingRepository = faceEmbeddingRepository;
        this.attendanceLogRepository = attendanceLogRepository;
        this.transactionTemplate = transactionTemplate;
        this.cooldownSeconds = cooldownSeconds;
    }

    public AttendanceLogResponse checkIn(MultipartFile file) {
        return processAttendance(file, AttendanceAction.CHECK_IN);
    }

    public AttendanceLogResponse checkOut(MultipartFile file) {
        return processAttendance(file, AttendanceAction.CHECK_OUT);
    }

    private AttendanceLogResponse processAttendance(MultipartFile file, AttendanceAction requestedAction) {
        // Bước 1 (NGOÀI transaction): Gửi 1 ảnh sang Python AI để lấy vector 512 số
        AiExtractResponse aiResponse = aiServiceClient.extractSingle(file);
        double[] probeEmbedding = aiResponse.data().embedding();
        Double livenessScore = aiResponse.data().livenessScore();

        // Bước 2 (Tìm danh tính): So khớp với toàn bộ embeddings trong MySQL
        List<FaceEmbeddingEntity> allEmbeddings = faceEmbeddingRepository.findAllWithUser();
        if (allEmbeddings.isEmpty()) {
            throw new AppException(ErrorCode.NO_REGISTERED_USERS);
        }

        MatchResult bestMatch = faceSimilarityService
                .findBestMatch(probeEmbedding, allEmbeddings)
                .orElseThrow(() -> new AppException(ErrorCode.FACE_NOT_RECOGNIZED));

        if (!faceSimilarityService.isRecognized(bestMatch.score())) {
            throw new AppException(ErrorCode.FACE_NOT_RECOGNIZED);
        }

        Long matchedUserId = bestMatch.user().getId();
        BigDecimal simScoreDecimal = BigDecimal.valueOf(bestMatch.score())
                .setScale(4, RoundingMode.HALF_UP);
        BigDecimal livenessDecimal = (livenessScore != null)
                ? BigDecimal.valueOf(livenessScore).setScale(4, RoundingMode.HALF_UP)
                : null;

        // Bước 3 (TRONG transaction): Khóa dòng user -> kiểm tra cooldown & trạng thái -> lưu log
        return transactionTemplate.execute(status -> {
            UserEntity lockedUser = userRepository.findByIdForUpdate(matchedUserId)
                    .orElseThrow(() -> new AppException(
                            ErrorCode.RESOURCE_NOT_FOUND,
                            "Không tìm thấy thông tin người dùng."
                    ));

            LocalDateTime now = LocalDateTime.now();
            LocalDate today = now.toLocalDate();

            Optional<AttendanceLogEntity> latestLogOpt = attendanceLogRepository
                    .findTopByUserIdAndLoggedAtBetweenOrderByLoggedAtDesc(
                            lockedUser.getId(),
                            today.atStartOfDay(),
                            today.atTime(LocalTime.MAX)
                    );

            if (latestLogOpt.isPresent()) {
                AttendanceLogEntity latestLog = latestLogOpt.get();
                long elapsedSeconds = Duration.between(latestLog.getLoggedAt(), now).getSeconds();
                if (elapsedSeconds < cooldownSeconds) {
                    long remaining = cooldownSeconds - Math.max(0, elapsedSeconds);
                    throw new AppException(
                            ErrorCode.COOLDOWN_ACTIVE,
                            "Bạn vừa điểm danh gần đây. Vui lòng chờ thêm " + remaining + " giây."
                    );
                }

                if (requestedAction == AttendanceAction.CHECK_IN
                        && latestLog.getAction() == AttendanceAction.CHECK_IN) {
                    throw new AppException(ErrorCode.ALREADY_CHECKED_IN);
                }
                if (requestedAction == AttendanceAction.CHECK_OUT
                        && latestLog.getAction() == AttendanceAction.CHECK_OUT) {
                    throw new AppException(ErrorCode.NOT_CHECKED_IN_YET);
                }
            } else if (requestedAction == AttendanceAction.CHECK_OUT) {
                throw new AppException(ErrorCode.NOT_CHECKED_IN_YET);
            }

            AttendanceLogEntity newLog = new AttendanceLogEntity(
                    lockedUser,
                    requestedAction,
                    simScoreDecimal,
                    livenessDecimal,
                    now
            );
            AttendanceLogEntity saved = attendanceLogRepository.save(newLog);
            return AttendanceLogResponse.from(saved);
        });
    }
}