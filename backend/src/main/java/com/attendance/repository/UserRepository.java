package com.attendance.repository;

import com.attendance.entity.UserEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    boolean existsByUserCode(String userCode);

    /**
     * Khóa dòng user bằng SELECT ... FOR UPDATE (Pessimistic Write Lock)
     * trong @Transactional để chống Race Condition khi nhiều request Check-in/out đến cùng lúc.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM UserEntity u WHERE u.id = :id")
    Optional<UserEntity> findByIdForUpdate(@Param("id") Long id);

    /**
     * Tìm kiếm người dùng theo từ khóa (userCode hoặc fullName) và lọc trạng thái đã/chưa có khuôn mặt.
     */
    @Query("""
            SELECT u FROM UserEntity u
            WHERE (:keyword IS NULL OR :keyword = ''
                   OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(u.userCode) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:hasFace IS NULL
                   OR (:hasFace = true AND EXISTS (SELECT 1 FROM FaceEmbeddingEntity fe WHERE fe.user.id = u.id))
                   OR (:hasFace = false AND NOT EXISTS (SELECT 1 FROM FaceEmbeddingEntity fe WHERE fe.user.id = u.id)))
            """)
    Page<UserEntity> searchUsers(
            @Param("keyword") String keyword,
            @Param("hasFace") Boolean hasFace,
            Pageable pageable
    );
}