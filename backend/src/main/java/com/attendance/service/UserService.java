package com.attendance.service;

import com.attendance.dto.common.PageResponse;
import com.attendance.dto.user.UserResponse;
import com.attendance.entity.AttendanceAction;
import com.attendance.entity.AttendanceLogEntity;
import com.attendance.entity.UserEntity;
import com.attendance.exception.AppException;
import com.attendance.exception.ErrorCode;
import com.attendance.repository.AttendanceLogRepository;
import com.attendance.repository.FaceEmbeddingRepository;
import com.attendance.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final FaceEmbeddingRepository faceEmbeddingRepository;
    private final AttendanceLogRepository attendanceLogRepository;

    public UserService(
            UserRepository userRepository,
            FaceEmbeddingRepository faceEmbeddingRepository,
            AttendanceLogRepository attendanceLogRepository
    ) {
        this.userRepository = userRepository;
        this.faceEmbeddingRepository = faceEmbeddingRepository;
        this.attendanceLogRepository = attendanceLogRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> getUsers(String keyword, Boolean hasFace, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        String normalizedKeyword = (keyword != null) ? keyword.trim() : null;
        Page<UserEntity> userPage = userRepository.searchUsers(normalizedKeyword, hasFace, pageable);

        List<Long> userIds = userPage.getContent().stream().map(UserEntity::getId).toList();
        if (userIds.isEmpty()) {
            return new PageResponse<>(List.of(), safePage, safeSize, 0, 0);
        }

        // Lấy hàng loạt trạng thái khuôn mặt & log hôm nay để tránh lỗi N+1 query
        Set<Long> userIdsWithFace = new HashSet<>(faceEmbeddingRepository.findUserIdsWithFace(userIds));
        Map<Long, AttendanceLogEntity> latestTodayLogByUser = getLatestTodayLogsMap(userIds);

        Page<UserResponse> responsePage = userPage.map(user -> {
            boolean registeredFace = userIdsWithFace.contains(user.getId());
            AttendanceLogEntity latestLog = latestTodayLogByUser.get(user.getId());
            return UserResponse.of(
                    user,
                    registeredFace,
                    resolveTodayStatus(latestLog),
                    latestLog != null ? latestLog.getLoggedAt() : null
            );
        });

        return PageResponse.from(responsePage);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng."));

        boolean hasFace = faceEmbeddingRepository.existsByUserId(id);
        LocalDate today = LocalDate.now();
        Optional<AttendanceLogEntity> latestLogOpt = attendanceLogRepository
                .findTopByUserIdAndLoggedAtBetweenOrderByLoggedAtDesc(
                        id,
                        today.atStartOfDay(),
                        today.atTime(LocalTime.MAX)
                );

        AttendanceLogEntity latestLog = latestLogOpt.orElse(null);
        return UserResponse.of(
                user,
                hasFace,
                resolveTodayStatus(latestLog),
                latestLog != null ? latestLog.getLoggedAt() : null
        );
    }

    @Transactional
    public void deleteUserFace(Long id) {
        if (!userRepository.existsById(id)) {
            throw new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng.");
        }
        faceEmbeddingRepository.deleteByUserId(id);
    }

    @Transactional
    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng.");
        }
        if (attendanceLogRepository.existsByUserId(id)) {
            throw new AppException(ErrorCode.USER_HAS_ATTENDANCE_LOGS);
        }
        userRepository.deleteById(id);
    }

    private Map<Long, AttendanceLogEntity> getLatestTodayLogsMap(List<Long> userIds) {
        LocalDate today = LocalDate.now();
        List<AttendanceLogEntity> todayLogs = attendanceLogRepository
                .findByUserIdInAndLoggedAtBetweenOrderByLoggedAtDesc(
                        userIds,
                        today.atStartOfDay(),
                        today.atTime(LocalTime.MAX)
                );

        Map<Long, AttendanceLogEntity> map = new HashMap<>();
        for (AttendanceLogEntity log : todayLogs) {
            // Danh sách đã sắp xếp mới nhất trước nên putIfAbsent luôn giữ lại bản ghi mới nhất
            map.putIfAbsent(log.getUser().getId(), log);
        }
        return map;
    }

    private String resolveTodayStatus(AttendanceLogEntity latestLog) {
        if (latestLog == null) {
            return "NOT_CHECKED_IN";
        }
        return latestLog.getAction() == AttendanceAction.CHECK_IN ? "CHECKED_IN" : "CHECKED_OUT";
    }
}