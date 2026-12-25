package com.attendance.dto.attendance;

import com.attendance.entity.AttendanceAction;
import com.attendance.entity.AttendanceLogEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AttendanceLogResponse(
        Long id,
        Long userId,
        String userCode,
        String fullName,
        AttendanceAction action,
        BigDecimal simScore,
        BigDecimal livenessScore,
        LocalDateTime loggedAt
) {
    public static AttendanceLogResponse from(AttendanceLogEntity entity) {
        return new AttendanceLogResponse(
                entity.getId(),
                entity.getUser().getId(),
                entity.getUser().getUserCode(),
                entity.getUser().getFullName(),
                entity.getAction(),
                entity.getSimScore(),
                entity.getLivenessScore(),
                entity.getLoggedAt()
        );
    }
}