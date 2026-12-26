package com.attendance.controller;

import com.attendance.dto.common.ApiResponse;
import com.attendance.dto.user.UserResponse;
import com.attendance.service.FaceEnrollmentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/faces")
public class FaceController {

    private final FaceEnrollmentService faceEnrollmentService;

    public FaceController(FaceEnrollmentService faceEnrollmentService) {
        this.faceEnrollmentService = faceEnrollmentService;
    }

    @PostMapping(value = "/enroll", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UserResponse>> enrollNewUser(
            @RequestParam("fullName") String fullName,
            @RequestParam("files") List<MultipartFile> files
    ) {
        UserResponse user = faceEnrollmentService.enrollNewUser(fullName, files);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Đăng ký người dùng và khuôn mặt thành công.", user));
    }

    @PostMapping(value = "/users/{id}/enroll", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<UserResponse> reEnrollExistingUser(
            @PathVariable Long id,
            @RequestParam("files") List<MultipartFile> files
    ) {
        UserResponse user = faceEnrollmentService.reEnrollExistingUser(id, files);
        return ApiResponse.ok("Đăng ký lại khuôn mặt thành công.", user);
    }
}