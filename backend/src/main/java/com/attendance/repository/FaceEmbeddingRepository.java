package com.attendance.repository;

import com.attendance.entity.FaceEmbeddingEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FaceEmbeddingRepository extends JpaRepository<FaceEmbeddingEntity, Long> {

    /**
     * Lấy toàn bộ embeddings kèm thông tin User trong 1 câu query duy nhất (tránh N+1)
     * để tính Cosine Similarity khi Enroll và Check-in/Check-out.
     */
    @Query("SELECT fe FROM FaceEmbeddingEntity fe JOIN FETCH fe.user")
    List<FaceEmbeddingEntity> findAllWithUser();

    boolean existsByUserId(Long userId);

    void deleteByUserId(Long userId);

    @Query("SELECT COUNT(DISTINCT fe.user.id) FROM FaceEmbeddingEntity fe")
    long countDistinctUsersWithFace();

    @Query("SELECT DISTINCT fe.user.id FROM FaceEmbeddingEntity fe WHERE fe.user.id IN :userIds")
    List<Long> findUserIdsWithFace(@Param("userIds") List<Long> userIds);
}