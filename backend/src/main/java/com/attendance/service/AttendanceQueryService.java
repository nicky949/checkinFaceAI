package com.attendance.service;

import com.attendance.dto.attendance.AttendanceDetailResponse;
import com.attendance.dto.attendance.AttendanceLogResponse;
import com.attendance.dto.common.PageResponse;
import com.attendance.entity.AttendanceAction;
import com.attendance.entity.AttendanceLogEntity;
import com.attendance.exception.AppException;
import com.attendance.exception.ErrorCode;
import com.attendance.repository.AttendanceLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class AttendanceQueryService {

    private final AttendanceLogRepository attendanceLogRepository;

    public AttendanceQueryService(AttendanceLogRepository attendanceLogRepository) {
        this.attendanceLogRepository = attendanceLogRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<AttendanceLogResponse> getAttendanceHistory(
            Long userId,
            LocalDate fromDate,
            LocalDate toDate,
            AttendanceAction action,
            int page,
            int size
    ) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new AppException(
                    ErrorCode.INVALID_REQUEST,
                    "Ngày bắt đầu (fromDate) không được lớn hơn ngày kết thúc (toDate)."
            );
        }

        LocalDateTime fromDateTime = (fromDate != null) ? fromDate.atStartOfDay() : null;
        LocalDateTime toDateTime = (toDate != null) ? toDate.atTime(LocalTime.MAX) : null;

        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "loggedAt"));

        Page<AttendanceLogEntity> logPage = attendanceLogRepository.searchLogs(
                userId, fromDateTime, toDateTime, action, pageable
        );

        return PageResponse.from(logPage.map(AttendanceLogResponse::from));
    }

    @Transactional(readOnly = true)
    public AttendanceDetailResponse getAttendanceDetail(Long id) {
        AttendanceLogEntity log = attendanceLogRepository.findByIdWithUser(id)
                .orElseThrow(() -> new AppException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Không tìm thấy bản ghi điểm danh."
                ));

        LocalDate logDate = log.getLoggedAt().toLocalDate();
        List<AttendanceLogEntity> sameDayEntities = attendanceLogRepository
                .findByUserIdAndLoggedAtBetweenOrderByLoggedAtAsc(
                        log.getUser().getId(),
                        logDate.atStartOfDay(),
                        logDate.atTime(LocalTime.MAX)
                );

        List<AttendanceLogResponse> sameDayLogs = sameDayEntities.stream()
                .map(AttendanceLogResponse::from)
                .toList();

        return new AttendanceDetailResponse(AttendanceLogResponse.from(log), sameDayLogs);
    }
}