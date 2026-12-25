from typing import List, Optional

from pydantic import BaseModel


class HealthResponse(BaseModel):
    """Schema trả về cho GET /api/ai/health."""

    status: str
    device: str
    antiSpoofEnabled: bool


class ExtractData(BaseModel):
    """Dữ liệu vector trích xuất từ 1 ảnh (Check-in / Check-out)."""

    embedding: List[float]
    dimension: int
    livenessScore: Optional[float] = None
    antiSpoofEnabled: bool


class ExtractResponse(BaseModel):
    """Schema trả về cho POST /api/ai/extract."""

    success: bool = True
    data: ExtractData


class EnrollExtractData(BaseModel):
    """Dữ liệu mean embedding trích xuất từ 3 ảnh đăng ký."""

    embedding: List[float]
    dimension: int
    numShots: int
    livenessScore: Optional[float] = None
    antiSpoofEnabled: bool


class EnrollExtractResponse(BaseModel):
    """Schema trả về cho POST /api/ai/extract-enroll."""

    success: bool = True
    data: EnrollExtractData


class ErrorResponse(BaseModel):
    """Schema trả về chuẩn hóa khi có lỗi (401, 422, 500)."""

    success: bool = False
    errorCode: str
    message: str