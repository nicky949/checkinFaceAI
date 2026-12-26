package com.attendance.dto.ai;

public record AiHealthResponse(
        String status,
        String device,
        boolean antiSpoofEnabled
) {
}