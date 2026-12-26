package com.attendance.dto.ai;

public record AiEnrollExtractResponse(
        boolean success,
        EnrollExtractData data
) {
    public record EnrollExtractData(
            double[] embedding,
            int dimension,
            int numShots,
            Double livenessScore,
            boolean antiSpoofEnabled
    ) {
    }
}