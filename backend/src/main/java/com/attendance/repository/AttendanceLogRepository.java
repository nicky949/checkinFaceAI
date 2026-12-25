package com.attendance.repository;

import com.attendance.entity.AttendanceAction;
import com.attendance.entity.AttendanceLogEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AttendanceLogRepository extends JpaRepository<AttendanceLogEntity, Long> {

    /**
     * Tìm bản ghi điểm danh gần nhất của 1 user trong khoảng thời gian (ví dụ hôm nay).
     * Tận dụng trực tiếp index idx_attendance_user_time (user_id, logged_at).
     */
    Optional<AttendanceLogEntity> findTopByUserIdAndLoggedAtBetweenOrderByLoggedAtDesc(
            Long userId,
            LocalDateTime start,
            LocalDateTime end
    );

    /**
     * Kiểm tra user đã từng có lịch sử điểm danh chưa (phục vụ chặn xóa user với mã 409).
     */
    boolean existsByUserId(Long userId);

    /**
     * Lấy toàn bộ các lượt điểm danh cùng ngày của 1 user (phục vụ GET /api/attendance/{id}).
     */
    List<AttendanceLogEntity> findByUserIdAndLoggedAtBetweenOrderByLoggedAtAsc(
            Long userId,
            LocalDateTime start,
            LocalDateTime end
    );

    /**
     * Lấy chi tiết 1 bản ghi điểm danh kèm thông tin User.
     */
    @Query("SELECT a FROM AttendanceLogEntity a JOIN FETCH a.user WHERE a.id = :id")
    Optional<AttendanceLogEntity> findByIdWithUser(@Param("id") Long id);

    /**
     * Lọc lịch sử điểm danh linh hoạt theo userId, khoảng thời gian và loại hành động (có phân trang).
     */
    @Query(
            value = """
                    SELECT a FROM AttendanceLogEntity a
                    JOIN FETCH a.user u
                    WHERE (:userId IS NULL OR u.id = :userId)
                      AND (:fromDateTime IS NULL OR a.loggedAt >= :fromDateTime)
                      AND (:toDateTime IS NULL OR a.loggedAt <= :toDateTime)
                      AND (:action IS NULL OR a.action = :action)
                    """,
            countQuery = """
                    SELECT COUNT(a) FROM AttendanceLogEntity a
                    WHERE (:userId IS NULL OR a.user.id = :userId)
                      AND (:fromDateTime IS NULL OR a.loggedAt >= :fromDateTime)
                      AND (:toDateTime IS NULL OR a.loggedAt <= :toDateTime)
                      AND (:action IS NULL OR a.action = :action)
                    """
    )
    Page<AttendanceLogEntity> searchLogs(
            @Param("userId") Long userId,
            @Param("fromDateTime") LocalDateTime fromDateTime,
            @Param("toDateTime") LocalDateTime toDateTime,
            @Param("action") AttendanceAction action,
            Pageable pageable
    );

    /**
     * Đếm số lượt CHECK_IN hoặc CHECK_OUT trong 1 khoảng thời gian (ví dụ hôm nay).
     */
    long countByActionAndLoggedAtBetween(
            AttendanceAction action,
            LocalDateTime start,
            LocalDateTime end
    );

    /**
     * Lấy N lượt điểm danh gần nhất kèm User (phục vụ Dashboard).
     */
    @Query("SELECT a FROM AttendanceLogEntity a JOIN FETCH a.user ORDER BY a.loggedAt DESC")
    List<AttendanceLogEntity> findRecentLogsWithUser(Pageable pageable);

    /**
     * Lấy các lượt điểm danh trong khoảng 7 ngày gần nhất để tổng hợp biểu đồ Dashboard.
     */
    List<AttendanceLogEntity> findByLoggedAtBetweenOrderByLoggedAtAsc(
            LocalDateTime start,
            LocalDateTime end
    );

    /**
     * Lấy các lượt điểm danh hôm nay của 1 nhóm user (phục vụ trạng thái hôm nay trên danh sách User).
     */
    List<AttendanceLogEntity> findByUserIdInAndLoggedAtBetweenOrderByLoggedAtDesc(
            List<Long> userIds,
            LocalDateTime start,
            LocalDateTime end
    );
}