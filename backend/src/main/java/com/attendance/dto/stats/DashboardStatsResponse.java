package com.attendance.dto.stats;

import com.attendance.dto.attendance.AttendanceLogResponse;

import java.time.LocalDate;
import java.util.List;

public record DashboardStatsResponse(
        long totalUsers,
        long usersWithFace,
        long todayCheckIns,
        long todayCheckOuts,
        List<DailyAttendanceStat> last7Days,
        List<AttendanceLogResponse> recentLogs
) {
    public record DailyAttendanceStat(
            LocalDate date,
            long checkIns,
            long checkOuts
    ) {
    }
}