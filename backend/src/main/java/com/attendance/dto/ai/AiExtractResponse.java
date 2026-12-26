package com.attendance.dto.ai;

public record AiExtractResponse(
        boolean success,
        ExtractData data) {
    public record ExtractData(
            double[] embedding,
            int dimension,
            Double livenessScore,
            boolean antiSpoofEnabled) {
    }
}