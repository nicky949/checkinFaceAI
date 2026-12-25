from contextlib import asynccontextmanager

import torch
from fastapi import FastAPI, HTTPException, Request, status
from fastapi.responses import JSONResponse

from app.api.routes import router as ai_router
from app.core.exceptions import FaceAIError
from app.services.face_engine import FaceEngine


@asynccontextmanager
async def lifespan(app: FastAPI):
    """
    Quản lý vòng đời server FastAPI:
    - Khi bật server (trước yield): khởi tạo FaceEngine 1 lần duy nhất.
    - Khi tắt server (sau yield): giải phóng model và bộ nhớ GPU (nếu có).
    """
    print("[AI Service] Đang nạp model MTCNN và InceptionResnetV1...")
    engine = FaceEngine()
    app.state.face_engine = engine
    print(
        f"[AI Service] Sẵn sàng! device={engine.device_name}, "
        f"antiSpoofEnabled={engine.anti_spoof_enabled}"
    )

    yield

    print("[AI Service] Đang tắt server và giải phóng tài nguyên...")
    app.state.face_engine = None
    if torch.cuda.is_available():
        torch.cuda.empty_cache()


app = FastAPI(
    title="AI Face Recognition Service",
    description="Stateless FastAPI microservice trích xuất vector khuôn mặt 512 chiều.",
    version="1.0.0",
    lifespan=lifespan,
)


@app.exception_handler(FaceAIError)
async def face_ai_error_handler(request: Request, exc: FaceAIError) -> JSONResponse:
    """Bắt mọi lỗi nghiệp vụ AI (0 mặt, >1 mặt, ảnh hỏng, spoof) -> HTTP 422."""
    return JSONResponse(
        status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
        content={
            "success": False,
            "errorCode": exc.error_code,
            "message": exc.message,
        },
    )


@app.exception_handler(HTTPException)
async def http_exception_handler(request: Request, exc: HTTPException) -> JSONResponse:
    """
    Chuẩn hóa lỗi HTTPException (ví dụ 401 UNAUTHORIZED_INTERNAL từ dependencies.py)
    để trả về đúng JSON format, không bị FastAPI bọc thêm lớp {"detail": ...}.
    """
    if isinstance(exc.detail, dict):
        return JSONResponse(status_code=exc.status_code, content=exc.detail)

    return JSONResponse(
        status_code=exc.status_code,
        content={
            "success": False,
            "errorCode": "HTTP_ERROR",
            "message": str(exc.detail),
        },
    )


@app.exception_handler(Exception)
async def unhandled_exception_handler(request: Request, exc: Exception) -> JSONResponse:
    """Bắt mọi lỗi không lường trước -> HTTP 500, không làm lộ stack trace ra ngoài."""
    print(f"[AI Service] Lỗi hệ thống không xác định: {exc}")
    return JSONResponse(
        status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
        content={
            "success": False,
            "errorCode": "INTERNAL_SERVER_ERROR",
            "message": "Đã xảy ra lỗi nội bộ trong dịch vụ AI.",
        },
    )


# Đăng ký toàn bộ endpoint của AI Service
app.include_router(ai_router)