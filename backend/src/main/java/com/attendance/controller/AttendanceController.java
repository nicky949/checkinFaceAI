package com.attendance.controller;

import com.attendance.dto.attendance.AttendanceDetailResponse;
import com.attendance.dto.attendance.AttendanceLogResponse;
import com.attendance.dto.common.ApiResponse;
import com.attendance.dto.common.PageResponse;
import com.attendance.entity.AttendanceAction;
import com.attendance.service.AttendanceQueryService;
import com.attendance.service.FaceAttendanceService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceQueryService attendanceQueryService;
    private final FaceAttendanceService faceAttendanceService;

    public AttendanceController(
            AttendanceQueryService attendanceQueryService,
            FaceAttendanceService faceAttendanceService
    ) {
        this.attendanceQueryService = attendanceQueryService;
        this.faceAttendanceService = faceAttendanceService;
    }

    @PostMapping(value = "/check-in", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<AttendanceLogResponse> checkIn(@RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(
                "Check-in thành công.",
                faceAttendanceService.checkIn(file)
        );
    }

    @PostMapping(value = "/check-out", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<AttendanceLogResponse> checkOut(@RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(
                "Check-out thành công.",
                faceAttendanceService.checkOut(file)
        );
    }

    @GetMapping
    public ApiResponse<PageResponse<AttendanceLogResponse>> getAttendanceHistory(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) AttendanceAction action,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(
                "Lấy lịch sử điểm danh thành công.",
                attendanceQueryService.getAttendanceHistory(userId, fromDate, toDate, action, page, size)
        );
    }

    @GetMapping("/{id}")
    public ApiResponse<AttendanceDetailResponse> getAttendanceDetail(@PathVariable Long id) {
        return ApiResponse.ok(
                "Lấy chi tiết điểm danh thành công.",
                attendanceQueryService.getAttendanceDetail(id)
        );
    }
}