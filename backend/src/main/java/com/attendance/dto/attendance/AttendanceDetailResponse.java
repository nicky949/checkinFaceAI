package com.attendance.dto.attendance;

import java.util.List;

public record AttendanceDetailResponse(
        AttendanceLogResponse log,
        List<AttendanceLogResponse> sameDayLogs
) {
}