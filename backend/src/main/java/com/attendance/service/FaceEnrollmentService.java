package com.attendance.service;

import com.attendance.client.AiServiceClient;
import com.attendance.dto.ai.AiEnrollExtractResponse;
import com.attendance.dto.ai.MatchResult;
import com.attendance.dto.user.UserResponse;
import com.attendance.entity.EmbeddingSourceType;
import com.attendance.entity.FaceEmbeddingEntity;
import com.attendance.entity.UserEntity;
import com.attendance.exception.AppException;
import com.attendance.exception.ErrorCode;
import com.attendance.repository.FaceEmbeddingRepository;
import com.attendance.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

@Service
public class FaceEnrollmentService {

    private final AiServiceClient aiServiceClient;
    private final FaceSimilarityService faceSimilarityService;
    private final UserCodeGenerator userCodeGenerator;
    private final UserRepository userRepository;
    private final FaceEmbeddingRepository faceEmbeddingRepository;
    private final TransactionTemplate transactionTemplate;

    public FaceEnrollmentService(
            AiServiceClient aiServiceClient,
            FaceSimilarityService faceSimilarityService,
            UserCodeGenerator userCodeGenerator,
            UserRepository userRepository,
            FaceEmbeddingRepository faceEmbeddingRepository,
            TransactionTemplate transactionTemplate
    ) {
        this.aiServiceClient = aiServiceClient;
        this.faceSimilarityService = faceSimilarityService;
        this.userCodeGenerator = userCodeGenerator;
        this.userRepository = userRepository;
        this.faceEmbeddingRepository = faceEmbeddingRepository;
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * Luồng 1: Đăng ký người dùng mới + 3 ảnh khuôn mặt (POST /api/faces/enroll).
     */
    public UserResponse enrollNewUser(String fullName, List<MultipartFile> files) {
        String normalizedName = validateFullName(fullName);

        // Bước 1 (NGOÀI transaction): Gọi Python AI trích xuất mean embedding từ 3 ảnh
        AiEnrollExtractResponse aiResponse = aiServiceClient.extractEnroll(files);
        double[] meanEmbedding = aiResponse.data().embedding();

        // Bước 2 (TRONG transaction): Kiểm tra trùng khuôn mặt -> sinh user_code -> lưu đồng thời 2 bảng
        return transactionTemplate.execute(status -> {
            ensureNotDuplicateFace(meanEmbedding);

            String userCode = userCodeGenerator.generateUniqueCode();
            UserEntity savedUser = userRepository.save(new UserEntity(userCode, normalizedName));

            FaceEmbeddingEntity embeddingEntity = new FaceEmbeddingEntity(
                    savedUser,
                    meanEmbedding,
                    EmbeddingSourceType.ENROLL
            );
            faceEmbeddingRepository.save(embeddingEntity);

            return UserResponse.of(savedUser, true, "NOT_CHECKED_IN", null);
        });
    }

    /**
     * Luồng 2: Đăng ký lại khuôn mặt cho user đã tồn tại nhưng chưa có mặt
     * (POST /api/faces/users/{id}/enroll).
     */
    public UserResponse reEnrollExistingUser(Long userId, List<MultipartFile> files) {
        // Kiểm tra sớm trước khi gọi Python (Fail Fast)
        if (!userRepository.existsById(userId)) {
            throw new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng.");
        }
        if (faceEmbeddingRepository.existsByUserId(userId)) {
            throw new AppException(ErrorCode.FACE_ALREADY_REGISTERED);
        }

        // Gọi Python AI ở NGOÀI transaction
        AiEnrollExtractResponse aiResponse = aiServiceClient.extractEnroll(files);
        double[] meanEmbedding = aiResponse.data().embedding();

        // Lưu vào DB trong 1 transaction
        return transactionTemplate.execute(status -> {
            UserEntity user = userRepository.findById(userId)
                    .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng."));

            if (faceEmbeddingRepository.existsByUserId(userId)) {
                throw new AppException(ErrorCode.FACE_ALREADY_REGISTERED);
            }

            ensureNotDuplicateFace(meanEmbedding);

            FaceEmbeddingEntity embeddingEntity = new FaceEmbeddingEntity(
                    user,
                    meanEmbedding,
                    EmbeddingSourceType.ENROLL
            );
            faceEmbeddingRepository.save(embeddingEntity);

            return UserResponse.of(user, true, "NOT_CHECKED_IN", null);
        });
    }

    private String validateFullName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new AppException(ErrorCode.INVALID_REQUEST, "Họ và tên không được để trống.");
        }
        String trimmed = fullName.trim();
        if (trimmed.length() > 120) {
            throw new AppException(ErrorCode.INVALID_REQUEST, "Họ và tên không được vượt quá 120 ký tự.");
        }
        return trimmed;
    }

    private void ensureNotDuplicateFace(double[] meanEmbedding) {
        List<FaceEmbeddingEntity> existingEmbeddings = faceEmbeddingRepository.findAllWithUser();
        Optional<MatchResult> bestMatchOpt = faceSimilarityService.findBestMatch(meanEmbedding, existingEmbeddings);

        if (bestMatchOpt.isPresent()) {
            MatchResult bestMatch = bestMatchOpt.get();
            if (faceSimilarityService.isDuplicate(bestMatch.score())) {
                UserEntity matchedUser = bestMatch.user();
                throw new AppException(
                        ErrorCode.FACE_DUPLICATE,
                        String.format(
                                "Khuôn mặt này đã được đăng ký cho %s (%s) với độ tương đồng %.2f%%.",
                                matchedUser.getFullName(),
                                matchedUser.getUserCode(),
                                bestMatch.score() * 100
                        )
                );
            }
        }
    }
}