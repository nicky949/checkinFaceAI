package com.attendance.client;

import com.attendance.dto.ai.AiEnrollExtractResponse;
import com.attendance.dto.ai.AiErrorResponse;
import com.attendance.dto.ai.AiExtractResponse;
import com.attendance.dto.ai.AiHealthResponse;
import com.attendance.exception.AppException;
import com.attendance.exception.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Component
public class AiServiceClient {

    private static final Logger log = LoggerFactory.getLogger(AiServiceClient.class);
    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5MB
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            MediaType.IMAGE_JPEG_VALUE,
            "image/jpg",
            MediaType.IMAGE_PNG_VALUE
    );

    private final RestClient aiRestClient;
    private final ObjectMapper objectMapper;

    public AiServiceClient(RestClient aiRestClient, ObjectMapper objectMapper) {
        this.aiRestClient = aiRestClient;
        this.objectMapper = objectMapper;
    }

    /**
     * Kiểm tra định dạng và dung lượng file ảnh đầu vào trước khi gửi sang Python.
     */
    public void validateImageFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.INVALID_IMAGE, "Tệp ảnh rỗng. Vui lòng chụp hoặc chọn ảnh hợp lệ.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new AppException(ErrorCode.INVALID_IMAGE, "Kích thước ảnh vượt quá giới hạn 5MB.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new AppException(ErrorCode.INVALID_IMAGE, "Chỉ hỗ trợ ảnh định dạng JPEG hoặc PNG.");
        }
    }

    /**
     * Gửi 1 ảnh sang Python POST /api/ai/extract (phục vụ Check-in / Check-out).
     */
    public AiExtractResponse extractSingle(MultipartFile file) {
        validateImageFile(file);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", toFilePart(file, "capture.jpg"));

        try {
            AiExtractResponse response = aiRestClient.post()
                    .uri("/api/ai/extract")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(AiExtractResponse.class);

            if (response == null || !response.success() || response.data() == null) {
                throw new AppException(ErrorCode.EXTRACT_FAILED, "Dịch vụ AI trả về dữ liệu không hợp lệ.");
            }
            return response;
        } catch (RestClientResponseException ex) {
            throw mapAiHttpError(ex);
        } catch (ResourceAccessException ex) {
            log.error("Không thể kết nối tới Python AI Service: {}", ex.getMessage());
            throw new AppException(ErrorCode.AI_SERVICE_UNAVAILABLE);
        }
    }

    /**
     * Gửi đúng 3 ảnh sang Python POST /api/ai/extract-enroll (phục vụ Đăng ký khuôn mặt).
     */
    public AiEnrollExtractResponse extractEnroll(List<MultipartFile> files) {
        if (files == null || files.size() != 3) {
            int count = (files == null) ? 0 : files.size();
            throw new AppException(
                    ErrorCode.INVALID_REQUEST,
                    "Đăng ký khuôn mặt yêu cầu đúng 3 ảnh, nhưng nhận được " + count + " ảnh."
            );
        }

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        for (int i = 0; i < files.size(); i++) {
            MultipartFile file = files.get(i);
            validateImageFile(file);
            body.add("files", toFilePart(file, "shot_" + (i + 1) + ".jpg"));
        }

        try {
            AiEnrollExtractResponse response = aiRestClient.post()
                    .uri("/api/ai/extract-enroll")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(AiEnrollExtractResponse.class);

            if (response == null || !response.success() || response.data() == null) {
                throw new AppException(ErrorCode.EXTRACT_FAILED, "Dịch vụ AI trả về dữ liệu đăng ký không hợp lệ.");
            }
            return response;
        } catch (RestClientResponseException ex) {
            throw mapAiHttpError(ex);
        } catch (ResourceAccessException ex) {
            log.error("Không thể kết nối tới Python AI Service: {}", ex.getMessage());
            throw new AppException(ErrorCode.AI_SERVICE_UNAVAILABLE);
        }
    }

    /**
     * Kiểm tra trạng thái Python AI Service (GET /api/ai/health).
     * Nếu Python đang tắt -> trả về status="DOWN" (không ném lỗi).
     */
    public AiHealthResponse checkHealth() {
        try {
            AiHealthResponse response = aiRestClient.get()
                    .uri("/api/ai/health")
                    .retrieve()
                    .body(AiHealthResponse.class);
            return response != null ? response : new AiHealthResponse("DOWN", "unknown", false);
        } catch (Exception ex) {
            log.warn("Python AI Service hiện không khả dụng: {}", ex.getMessage());
            return new AiHealthResponse("DOWN", "unknown", false);
        }
    }

    /**
     * Đọc file 1 lần vào RAM dưới dạng ByteArrayResource kèm tên file và Content-Type.
     */
    private HttpEntity<ByteArrayResource> toFilePart(MultipartFile file, String fallbackFilename) {
        try {
            byte[] bytes = file.getBytes();
            String filename = (file.getOriginalFilename() != null && !file.getOriginalFilename().isBlank())
                    ? file.getOriginalFilename()
                    : fallbackFilename;

            ByteArrayResource resource = new ByteArrayResource(bytes) {
                @Override
                public String getFilename() {
                    return filename;
                }
            };

            HttpHeaders headers = new HttpHeaders();
            String contentType = file.getContentType() != null ? file.getContentType() : MediaType.IMAGE_JPEG_VALUE;
            headers.setContentType(MediaType.parseMediaType(contentType));
            return new HttpEntity<>(resource, headers);
        } catch (IOException ex) {
            throw new AppException(ErrorCode.INVALID_IMAGE, "Không thể đọc dữ liệu tệp ảnh.");
        }
    }

    /**
     * Chuyển đổi mã lỗi JSON từ Python (422, 401, 500...) thành AppException chuẩn của Spring Boot.
     */
    private AppException mapAiHttpError(RestClientResponseException ex) {
        String responseBody = ex.getResponseBodyAsString();
        try {
            AiErrorResponse aiError = objectMapper.readValue(responseBody, AiErrorResponse.class);
            if (aiError != null && aiError.errorCode() != null) {
                ErrorCode mapped = resolveErrorCode(aiError.errorCode());
                return new AppException(mapped, aiError.message());
            }
        } catch (Exception parseEx) {
            log.warn("Không thể parse JSON lỗi từ Python AI Service: {}", responseBody);
        }

        if (ex.getStatusCode().value() == 401) {
            return new AppException(ErrorCode.UNAUTHORIZED_INTERNAL);
        }
        return new AppException(ErrorCode.AI_SERVICE_UNAVAILABLE);
    }

    private ErrorCode resolveErrorCode(String code) {
        return switch (code) {
            case "INVALID_IMAGE" -> ErrorCode.INVALID_IMAGE;
            case "NO_FACE_DETECTED" -> ErrorCode.NO_FACE_DETECTED;
            case "MULTIPLE_FACES_DETECTED" -> ErrorCode.MULTIPLE_FACES_DETECTED;
            case "SPOOF_DETECTED" -> ErrorCode.SPOOF_DETECTED;
            case "EXTRACT_FAILED" -> ErrorCode.EXTRACT_FAILED;
            case "UNAUTHORIZED_INTERNAL" -> ErrorCode.UNAUTHORIZED_INTERNAL;
            default -> ErrorCode.AI_SERVICE_UNAVAILABLE;
        };
    }
}