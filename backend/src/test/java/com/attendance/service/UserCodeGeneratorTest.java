package com.attendance.service;

import com.attendance.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserCodeGeneratorTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserCodeGenerator userCodeGenerator;

    @Test
    void generateUniqueCode_shouldMatchCEAndSixDigits() {
        when(userRepository.existsByUserCode(anyString())).thenReturn(false);

        String code = userCodeGenerator.generateUniqueCode();

        assertTrue(code.matches("^CE\\d{6}$"), "Mã sinh ra phải có dạng CExxxxxx, nhận được: " + code);
    }

    @Test
    void generateUniqueCode_whenDuplicateOccurs_shouldRetryUntilUnique() {
        // Giả lập 2 lần đầu bị trùng mã trong DB, lần thứ 3 không trùng
        when(userRepository.existsByUserCode(anyString())).thenReturn(true, true, false);

        String code = userCodeGenerator.generateUniqueCode();

        assertTrue(code.matches("^CE\\d{6}$"));
        verify(userRepository, times(3)).existsByUserCode(anyString());
    }
}