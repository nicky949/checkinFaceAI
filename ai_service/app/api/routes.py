from typing import List

from fastapi import APIRouter, Depends, File, UploadFile
from fastapi.concurrency import run_in_threadpool

from app.api.dependencies import get_face_engine, verify_internal_api_key
from app.schemas.response import (
    EnrollExtractData,
    EnrollExtractResponse,
    ErrorResponse,
    ExtractData,
    ExtractResponse,
    HealthResponse,
)
from app.services.face_engine import FaceEngine

router = APIRouter(prefix="/api/ai", tags=["AI Face Service"])


@router.get(
    "/health",
    response_model=HealthResponse,
    summary="Kiểm tra trạng thái dịch vụ AI",
)
async def health_check(
    engine: FaceEngine = Depends(get_face_engine),
) -> HealthResponse:
    """
    Endpoint công khai nội bộ (không yêu cầu X-Internal-Api-Key).
    Trả về trạng thái sẵn sàng của model, thiết bị đang chạy và trạng thái Anti-Spoof.
    """
    return HealthResponse(
        status="UP",
        device=engine.device_name,
        antiSpoofEnabled=engine.anti_spoof_enabled,
    )


@router.post(
    "/extract",
    response_model=ExtractResponse,
    dependencies=[Depends(verify_internal_api_key)],
    responses={
        401: {"model": ErrorResponse},
        422: {"model": ErrorResponse},
    },
    summary="Trích xuất vector 512 chiều từ 1 ảnh (Check-in / Check-out)",
)
async def extract_single_face(
    file: UploadFile = File(..., description="1 ảnh khuôn mặt (JPEG/PNG)"),
    engine: FaceEngine = Depends(get_face_engine),
) -> ExtractResponse:
    """
    Nhận 1 ảnh qua multipart/form-data (field: file),
    đọc bytes trên RAM và chạy FaceEngine.extract_single trong threadpool.
    """
    try:
        image_bytes = await file.read()
    finally:
        await file.close()

    emb_tensor, liveness_score = await run_in_threadpool(
        engine.extract_single, image_bytes
    )
    embedding = emb_tensor.tolist()

    return ExtractResponse(
        success=True,
        data=ExtractData(
            embedding=embedding,
            dimension=len(embedding),
            livenessScore=liveness_score,
            antiSpoofEnabled=engine.anti_spoof_enabled,
        ),
    )


@router.post(
    "/extract-enroll",
    response_model=EnrollExtractResponse,
    dependencies=[Depends(verify_internal_api_key)],
    responses={
        401: {"model": ErrorResponse},
        422: {"model": ErrorResponse},
    },
    summary="Trích xuất 1 mean embedding 512 chiều từ 3 ảnh đăng ký",
)
async def extract_enroll_faces(
    files: List[UploadFile] = File(..., description="Đúng 3 ảnh khuôn mặt (JPEG/PNG)"),
    engine: FaceEngine = Depends(get_face_engine),
) -> EnrollExtractResponse:
    """
    Nhận 3 ảnh qua multipart/form-data (field: files),
    đọc toàn bộ bytes trên RAM và chạy FaceEngine.extract_mean_for_enroll trong threadpool.
    """
    images_bytes: List[bytes] = []
    for upload_file in files:
        try:
            images_bytes.append(await upload_file.read())
        finally:
            await upload_file.close()

    mean_embedding, avg_liveness = await run_in_threadpool(
        engine.extract_mean_for_enroll, images_bytes
    )

    return EnrollExtractResponse(
        success=True,
        data=EnrollExtractData(
            embedding=mean_embedding,
            dimension=len(mean_embedding),
            numShots=len(images_bytes),
            livenessScore=avg_liveness,
            antiSpoofEnabled=engine.anti_spoof_enabled,
        ),
    )