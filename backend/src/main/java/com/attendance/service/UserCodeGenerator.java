package com.attendance.service;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

import com.attendance.exception.AppException;
import com.attendance.exception.ErrorCode;
import com.attendance.repository.UserRepository;

@Component
public class UserCodeGenerator {
    private static final String PREFIX = "CE";
    private static final int MIN_NUMBER = 100_000;
    private static final int BOUND = 900_000; // 100000 .. 999999
    private static final int MAX_ATTEMPTS = 20;

    private final UserRepository userRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public UserCodeGenerator(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Sinh mã user_code duy nhất dạng CExxxxxx (8 ký tự).
     * Kiểm tra tồn tại trong bảng users; thử lại tối đa 20 lần nếu ngẫu nhiên bị
     * trùng.
     */
    public String generateUniqueCode() {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            int number = MIN_NUMBER + secureRandom.nextInt(BOUND);
            String candidate = PREFIX + number;
            if (!userRepository.existsByUserCode(candidate)) {
                return candidate;
            }
        }
        throw new AppException(
                ErrorCode.INTERNAL_SERVER_ERROR,
                "Không thể tạo mã người dùng duy nhất. Vui lòng thử lại.");
    }
}