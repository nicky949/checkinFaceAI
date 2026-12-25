import secrets
from typing import Optional

from fastapi import Header, HTTPException, Request, status

from app.core.config import settings
from app.services.face_engine import FaceEngine


def verify_internal_api_key(
    x_internal_api_key: Optional[str] = Header(
        default=None, alias="X-Internal-Api-Key"
    ),
) -> None:
    """
    Kiểm tra header X-Internal-Api-Key gửi từ Spring Boot.
    Nếu thiếu hoặc sai khóa -> trả HTTP 401 với mã lỗi UNAUTHORIZED_INTERNAL.
    """
    if not x_internal_api_key or not secrets.compare_digest(
        x_internal_api_key, settings.INTERNAL_API_KEY
    ):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={
                "success": False,
                "errorCode": "UNAUTHORIZED_INTERNAL",
                "message": "Thiếu hoặc sai khóa xác thực nội bộ X-Internal-Api-Key.",
            },
        )


def get_face_engine(request: Request) -> FaceEngine:
    """
    Lấy instance FaceEngine duy nhất đã được khởi tạo trong lifespan (main.py).
    """
    engine: Optional[FaceEngine] = getattr(request.app.state, "face_engine", None)
    if engine is None:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={
                "success": False,
                "errorCode": "AI_SERVICE_UNAVAILABLE",
                "message": "Mô hình AI chưa sẵn sàng.",
            },
        )
    return engine