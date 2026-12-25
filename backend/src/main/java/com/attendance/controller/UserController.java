package com.attendance.controller;

import com.attendance.dto.common.ApiResponse;
import com.attendance.dto.common.PageResponse;
import com.attendance.dto.user.UserResponse;
import com.attendance.service.UserService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ApiResponse<PageResponse<UserResponse>> getUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean hasFace,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(
                "Lấy danh sách người dùng thành công.",
                userService.getUsers(keyword, hasFace, page, size)
        );
    }

    @GetMapping("/{id}")
    public ApiResponse<UserResponse> getUserById(@PathVariable Long id) {
        return ApiResponse.ok(
                "Lấy thông tin người dùng thành công.",
                userService.getUserById(id)
        );
    }

    @DeleteMapping("/{id}/face")
    public ApiResponse<Void> deleteUserFace(@PathVariable Long id) {
        userService.deleteUserFace(id);
        return ApiResponse.ok("Đã xóa dữ liệu khuôn mặt của người dùng.");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ApiResponse.ok("Đã xóa người dùng thành công.");
    }
}