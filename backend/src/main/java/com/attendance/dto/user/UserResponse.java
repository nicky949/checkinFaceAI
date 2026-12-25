package com.attendance.dto.user;

import com.attendance.entity.UserEntity;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String userCode,
        String fullName,
        LocalDateTime createdAt,
        boolean hasFace,
        String todayStatus,
        LocalDateTime lastLoggedAt
) {
    public static UserResponse of(
            UserEntity user,
            boolean hasFace,
            String todayStatus,
            LocalDateTime lastLoggedAt
    ) {
        return new UserResponse(
                user.getId(),
                user.getUserCode(),
                user.getFullName(),
                user.getCreatedAt(),
                hasFace,
                todayStatus,
                lastLoggedAt
        );
    }
}