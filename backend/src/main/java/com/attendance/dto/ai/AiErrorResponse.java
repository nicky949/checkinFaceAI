package com.attendance.dto.ai;

public record AiErrorResponse(
        boolean success,
        String errorCode,
        String message
) {
}