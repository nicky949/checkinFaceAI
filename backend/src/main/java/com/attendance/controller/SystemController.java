package com.attendance.controller;

import com.attendance.client.AiServiceClient;
import com.attendance.dto.ai.AiHealthResponse;
import com.attendance.dto.common.ApiResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system")
public class SystemController {

    private final JdbcTemplate jdbcTemplate;
    private final AiServiceClient aiServiceClient;

    public SystemController(JdbcTemplate jdbcTemplate, AiServiceClient aiServiceClient) {
        this.jdbcTemplate = jdbcTemplate;
        this.aiServiceClient = aiServiceClient;
    }

    @GetMapping("/health")
    public ApiResponse<SystemHealthResponse> health() {
        String dbStatus = checkDatabase();
        AiHealthResponse aiHealth = aiServiceClient.checkHealth();

        SystemHealthResponse response = new SystemHealthResponse(
                "UP",
                dbStatus,
                aiHealth.status(),
                aiHealth.device(),
                aiHealth.antiSpoofEnabled()
        );
        return ApiResponse.ok("Kiểm tra trạng thái hệ thống thành công.", response);
    }

    private String checkDatabase() {
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return (result != null && result == 1) ? "UP" : "DOWN";
        } catch (Exception ex) {
            return "DOWN";
        }
    }

    public record SystemHealthResponse(
            String backend,
            String database,
            String aiService,
            String aiDevice,
            boolean antiSpoofEnabled
    ) {
    }
}