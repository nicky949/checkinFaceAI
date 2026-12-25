package com.attendance.controller;

import com.attendance.dto.common.ApiResponse;
import com.attendance.dto.stats.DashboardStatsResponse;
import com.attendance.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/dashboard")
    public ApiResponse<DashboardStatsResponse> getDashboardStats() {
        return ApiResponse.ok(
                "Lấy thống kê Dashboard thành công.",
                statsService.getDashboardStats()
        );
    }
}