package com.attendance.service;

import com.attendance.client.AiServiceClient;
import com.attendance.dto.ai.AiExtractResponse;
import com.attendance.dto.attendance.AttendanceLogResponse;
import com.attendance.entity.AttendanceAction;
import com.attendance.entity.AttendanceLogEntity;
import com.attendance.entity.EmbeddingSourceType;
import com.attendance.entity.FaceEmbeddingEntity;
import com.attendance.entity.UserEntity;
import com.attendance.exception.AppException;
import com.attendance.exception.ErrorCode;
import com.attendance.repository.AttendanceLogRepository;
import com.attendance.repository.FaceEmbeddingRepository;
import com.attendance.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FaceAttendanceServiceTest {

    @Mock
    private AiServiceClient aiServiceClient;
    @Mock
    private UserRepository userRepository;
    @Mock
    private FaceEmbeddingRepository faceEmbeddingRepository;
    @Mock
    private AttendanceLogRepository attendanceLogRepository;
    @Mock
    private TransactionTemplate transactionTemplate;

    private FaceAttendanceService faceAttendanceService;
    private UserEntity sampleUser;
    private double[] unitVector;
    private MockMultipartFile dummyImage;

    @BeforeEach
    void setUp() {
        FaceSimilarityService similarityService = new FaceSimilarityService(0.65, 0.78);
        faceAttendanceService = new FaceAttendanceService(
                aiServiceClient,
                similarityService,
                userRepository,
                faceEmbeddingRepository,
                attendanceLogRepository,
                transactionTemplate,
                300L
        );

        sampleUser = new UserEntity("CE123456", "Nguyễn Văn Test");
        sampleUser.setId(1L);

        unitVector = new double[512];
        unitVector[0] = 1.0;

        dummyImage = new MockMultipartFile("file", "face.jpg", "image/jpeg", new byte[]{1, 2, 3});

        // Giả lập TransactionTemplate thực thi trực tiếp callback
        lenient().when(transactionTemplate.execute(any())).thenAnswer(inv -> {
            TransactionCallback<?> cb = inv.getArgument(0);
            return cb.doInTransaction(null);
        });

        // Giả lập Python AI trả về vector khớp 100% với sampleUser
        AiExtractResponse aiRes = new AiExtractResponse(
                true,
                new AiExtractResponse.ExtractData(unitVector, 512, null, false)
        );
        when(aiServiceClient.extractSingle(any())).thenReturn(aiRes);
        when(faceEmbeddingRepository.findAllWithUser()).thenReturn(
                List.of(new FaceEmbeddingEntity(sampleUser, unitVector, EmbeddingSourceType.ENROLL))
        );
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(sampleUser));
    }

    @Test
    void checkIn_firstTimeToday_shouldSucceed() {
        when(attendanceLogRepository.findTopByUserIdAndLoggedAtBetweenOrderByLoggedAtDesc(eq(1L), any(), any()))
                .thenReturn(Optional.empty());
        when(attendanceLogRepository.save(any(AttendanceLogEntity.class))).thenAnswer(inv -> {
            AttendanceLogEntity entity = inv.getArgument(0);
            entity.setId(10L);
            return entity;
        });

        AttendanceLogResponse res = faceAttendanceService.checkIn(dummyImage);

        assertEquals("CE123456", res.userCode());
        assertEquals(AttendanceAction.CHECK_IN, res.action());
        assertEquals(0, new BigDecimal("1.0000").compareTo(res.simScore()));
    }

    @Test
    void checkIn_withinCooldown_shouldThrowCooldownActive() {
        AttendanceLogEntity recentLog = new AttendanceLogEntity(
                sampleUser, AttendanceAction.CHECK_IN, new BigDecimal("0.9500"), null,
                LocalDateTime.now().minusSeconds(15)
        );
        when(attendanceLogRepository.findTopByUserIdAndLoggedAtBetweenOrderByLoggedAtDesc(eq(1L), any(), any()))
                .thenReturn(Optional.of(recentLog));

        AppException ex = assertThrows(AppException.class, () -> faceAttendanceService.checkIn(dummyImage));
        assertEquals(ErrorCode.COOLDOWN_ACTIVE, ex.getErrorCode());
    }

    @Test
    void checkIn_alreadyCheckedInAfterCooldown_shouldThrowAlreadyCheckedIn() {
        AttendanceLogEntity olderLog = new AttendanceLogEntity(
                sampleUser, AttendanceAction.CHECK_IN, new BigDecimal("0.9500"), null,
                LocalDateTime.now().minusSeconds(400)
        );
        when(attendanceLogRepository.findTopByUserIdAndLoggedAtBetweenOrderByLoggedAtDesc(eq(1L), any(), any()))
                .thenReturn(Optional.of(olderLog));

        AppException ex = assertThrows(AppException.class, () -> faceAttendanceService.checkIn(dummyImage));
        assertEquals(ErrorCode.ALREADY_CHECKED_IN, ex.getErrorCode());
    }

    @Test
    void checkOut_whenNotCheckedInYet_shouldThrowNotCheckedInYet() {
        when(attendanceLogRepository.findTopByUserIdAndLoggedAtBetweenOrderByLoggedAtDesc(eq(1L), any(), any()))
                .thenReturn(Optional.empty());

        AppException ex = assertThrows(AppException.class, () -> faceAttendanceService.checkOut(dummyImage));
        assertEquals(ErrorCode.NOT_CHECKED_IN_YET, ex.getErrorCode());
    }
}