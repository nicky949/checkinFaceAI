package com.attendance.service;

import com.attendance.dto.attendance.AttendanceLogResponse;
import com.attendance.dto.stats.DashboardStatsResponse;
import com.attendance.dto.stats.DashboardStatsResponse.DailyAttendanceStat;
import com.attendance.entity.AttendanceAction;
import com.attendance.entity.AttendanceLogEntity;
import com.attendance.repository.AttendanceLogRepository;
import com.attendance.repository.FaceEmbeddingRepository;
import com.attendance.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatsService {

    private final UserRepository userRepository;
    private final FaceEmbeddingRepository faceEmbeddingRepository;
    private final AttendanceLogRepository attendanceLogRepository;

    public StatsService(
            UserRepository userRepository,
            FaceEmbeddingRepository faceEmbeddingRepository,
            AttendanceLogRepository attendanceLogRepository
    ) {
        this.userRepository = userRepository;
        this.faceEmbeddingRepository = faceEmbeddingRepository;
        this.attendanceLogRepository = attendanceLogRepository;
    }

    @Transactional(readOnly = true)
    public DashboardStatsResponse getDashboardStats() {
        long totalUsers = userRepository.count();
        long usersWithFace = faceEmbeddingRepository.countDistinctUsersWithFace();

        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime todayEnd = today.atTime(LocalTime.MAX);

        long todayCheckIns = attendanceLogRepository.countByActionAndLoggedAtBetween(
                AttendanceAction.CHECK_IN, todayStart, todayEnd
        );
        long todayCheckOuts = attendanceLogRepository.countByActionAndLoggedAtBetween(
                AttendanceAction.CHECK_OUT, todayStart, todayEnd
        );

        List<DailyAttendanceStat> last7Days = buildLast7DaysStats(today, todayEnd);

        List<AttendanceLogResponse> recentLogs = attendanceLogRepository
                .findRecentLogsWithUser(PageRequest.of(0, 10))
                .stream()
                .map(AttendanceLogResponse::from)
                .toList();

        return new DashboardStatsResponse(
                totalUsers,
                usersWithFace,
                todayCheckIns,
                todayCheckOuts,
                last7Days,
                recentLogs
        );
    }

    private List<DailyAttendanceStat> buildLast7DaysStats(LocalDate today, LocalDateTime todayEnd) {
        LocalDate startDate = today.minusDays(6);

        // Tạo sẵn đủ 7 ngày liên tiếp (mặc định checkIns=0, checkOuts=0) để biểu đồ không bị khuyết ngày
        Map<LocalDate, long[]> countsByDate = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            countsByDate.put(startDate.plusDays(i), new long[]{0L, 0L});
        }

        List<AttendanceLogEntity> logs = attendanceLogRepository
                .findByLoggedAtBetweenOrderByLoggedAtAsc(startDate.atStartOfDay(), todayEnd);

        for (AttendanceLogEntity log : logs) {
            LocalDate logDate = log.getLoggedAt().toLocalDate();
            long[] counts = countsByDate.get(logDate);
            if (counts != null) {
                if (log.getAction() == AttendanceAction.CHECK_IN) {
                    counts[0]++;
                } else if (log.getAction() == AttendanceAction.CHECK_OUT) {
                    counts[1]++;
                }
            }
        }

        List<DailyAttendanceStat> result = new ArrayList<>();
        for (Map.Entry<LocalDate, long[]> entry : countsByDate.entrySet()) {
            result.add(new DailyAttendanceStat(entry.getKey(), entry.getValue()[0], entry.getValue()[1]));
        }
        return result;
    }
}