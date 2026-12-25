class FaceAIErrorCode:
    """
    Danh sách mã lỗi chuẩn hóa cho Python AI Service,
    khớp 100% với Bảng mã lỗi (Mục 6.2) trong API Contract.
    """

    INVALID_IMAGE = "INVALID_IMAGE"
    NO_FACE_DETECTED = "NO_FACE_DETECTED"
    MULTIPLE_FACES_DETECTED = "MULTIPLE_FACES_DETECTED"
    SPOOF_DETECTED = "SPOOF_DETECTED"
    EXTRACT_FAILED = "EXTRACT_FAILED"


class FaceAIError(Exception):
    """
    Ngoại lệ chuẩn hóa cho mọi lỗi xử lý ảnh và nhận diện khuôn mặt.
    FastAPI Global Exception Handler (P2-T5) sẽ bắt lỗi này và trả về HTTP 422
    kèm JSON { "success": false, "errorCode": ..., "message": ... }.
    """

    def __init__(self, error_code: str, message: str) -> None:
        self.error_code = error_code
        self.message = message
        super().__init__(message)