package com.attendance.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    INVALID_IMAGE(HttpStatus.BAD_REQUEST, "Tệp ảnh không hợp lệ hoặc bị hỏng."),
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "Dữ liệu yêu cầu không hợp lệ."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy dữ liệu yêu cầu."),
    NO_FACE_DETECTED(HttpStatus.UNPROCESSABLE_ENTITY, "Không phát hiện khuôn mặt rõ nét trong ảnh."),
    MULTIPLE_FACES_DETECTED(HttpStatus.UNPROCESSABLE_ENTITY, "Phát hiện nhiều hơn một khuôn mặt trong ảnh."),
    SPOOF_DETECTED(HttpStatus.UNPROCESSABLE_ENTITY, "Phát hiện dấu hiệu giả mạo khuôn mặt."),
    EXTRACT_FAILED(HttpStatus.UNPROCESSABLE_ENTITY, "Không thể trích xuất đặc trưng khuôn mặt."),
    FACE_DUPLICATE(HttpStatus.CONFLICT, "Khuôn mặt này đã được đăng ký trong hệ thống."),
    FACE_ALREADY_REGISTERED(HttpStatus.CONFLICT,
            "Người dùng đã có dữ liệu khuôn mặt. Vui lòng xóa trước khi đăng ký lại."),
    FACE_NOT_RECOGNIZED(HttpStatus.NOT_FOUND, "Không nhận diện được khuôn mặt trong hệ thống."),
    NO_REGISTERED_USERS(HttpStatus.NOT_FOUND, "Hệ thống chưa có dữ liệu khuôn mặt nào."),
    ALREADY_CHECKED_IN(HttpStatus.CONFLICT, "Người dùng đã Check-in hôm nay."),
    NOT_CHECKED_IN_YET(HttpStatus.CONFLICT, "Người dùng chưa Check-in hôm nay nên không thể Check-out."),
    COOLDOWN_ACTIVE(HttpStatus.TOO_MANY_REQUESTS,
            "Bạn vừa điểm danh gần đây. Vui lòng chờ thêm trước khi thực hiện lại."),
    USER_HAS_ATTENDANCE_LOGS(HttpStatus.CONFLICT, "Không thể xóa người dùng vì đã có lịch sử điểm danh."),
    UNAUTHORIZED_INTERNAL(HttpStatus.UNAUTHORIZED, "Xác thực nội bộ với dịch vụ AI thất bại."),
    AI_SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Dịch vụ AI đang tạm gián đoạn. Vui lòng thử lại sau."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Đã xảy ra lỗi hệ thống không xác định.");

    private final HttpStatus status;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, String defaultMessage) {
        this.status = status;
        this.defaultMessage = defaultMessage;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}