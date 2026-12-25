package com.attendance.service;

import com.attendance.dto.ai.MatchResult;
import com.attendance.entity.FaceEmbeddingEntity;
import com.attendance.entity.UserEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class FaceSimilarityService {

    public static final int EMBEDDING_DIMENSION = 512;

    private final double simThreshold;
    private final double dupThreshold;

    public FaceSimilarityService(
            @Value("${app.face.sim-threshold:0.65}") double simThreshold,
            @Value("${app.face.dup-threshold:0.78}") double dupThreshold
    ) {
        this.simThreshold = simThreshold;
        this.dupThreshold = dupThreshold;
    }

    /**
     * Tính Cosine Similarity giữa 2 vector 512 chiều.
     * Kết quả nằm trong khoảng [-1.0, 1.0]; càng gần 1.0 thì 2 khuôn mặt càng giống nhau.
     */
    public double cosineSimilarity(double[] a, double[] b) {
        if (a == null || b == null
                || a.length != EMBEDDING_DIMENSION
                || b.length != EMBEDDING_DIMENSION) {
            throw new IllegalArgumentException(
                    "Cả hai vector embedding phải có đúng " + EMBEDDING_DIMENSION + " chiều."
            );
        }

        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (int i = 0; i < EMBEDDING_DIMENSION; i++) {
            dotProduct += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }

        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }
        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    /**
     * So sánh vector đầu vào (probeEmbedding) với toàn bộ embeddings trong MySQL
     * và trả về người dùng có điểm Cosine Similarity cao nhất.
     */
    public Optional<MatchResult> findBestMatch(
            double[] probeEmbedding,
            List<FaceEmbeddingEntity> candidates
    ) {
        if (candidates == null || candidates.isEmpty()) {
            return Optional.empty();
        }

        UserEntity bestUser = null;
        double bestScore = Double.NEGATIVE_INFINITY;

        for (FaceEmbeddingEntity candidate : candidates) {
            double[] stored = candidate.getEmbedding();
            if (stored == null || stored.length != EMBEDDING_DIMENSION) {
                continue;
            }
            double score = cosineSimilarity(probeEmbedding, stored);
            if (score > bestScore) {
                bestScore = score;
                bestUser = candidate.getUser();
            }
        }

        return bestUser != null
                ? Optional.of(new MatchResult(bestUser, bestScore))
                : Optional.empty();
    }

    /** Kiểm tra trùng khuôn mặt khi đăng ký (mặc định >= 0.78). */
    public boolean isDuplicate(double score) {
        return score >= dupThreshold;
    }

    /** Kiểm tra nhận diện thành công khi Check-in / Check-out (mặc định >= 0.65). */
    public boolean isRecognized(double score) {
        return score >= simThreshold;
    }

    public double getSimThreshold() {
        return simThreshold;
    }

    public double getDupThreshold() {
        return dupThreshold;
    }
}