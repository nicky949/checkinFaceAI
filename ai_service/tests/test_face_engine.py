import io
import math
from unittest.mock import patch

import numpy as np
import pytest
import torch
from PIL import Image

from app.core.exceptions import FaceAIError, FaceAIErrorCode
from app.services.face_engine import FaceEngine


@pytest.fixture(scope="module")
def engine() -> FaceEngine:
    """Khởi tạo FaceEngine 1 lần duy nhất cho toàn bộ file test để chạy nhanh."""
    return FaceEngine()


def make_blank_jpeg() -> bytes:
    buf = io.BytesIO()
    Image.new("RGB", (200, 200), (150, 150, 150)).save(buf, format="JPEG")
    return buf.getvalue()


def test_invalid_image_raises_error(engine: FaceEngine):
    with pytest.raises(FaceAIError) as exc_info:
        engine.extract_single(b"day khong phai file anh")
    assert exc_info.value.error_code == FaceAIErrorCode.INVALID_IMAGE


def test_zero_face_raises_no_face_detected(engine: FaceEngine):
    blank_img = make_blank_jpeg()
    with pytest.raises(FaceAIError) as exc_info:
        engine.extract_single(blank_img)
    assert exc_info.value.error_code == FaceAIErrorCode.NO_FACE_DETECTED


def test_multiple_faces_raises_error(engine: FaceEngine):
    blank_img = make_blank_jpeg()
    fake_boxes = np.array([[10, 10, 80, 80], [100, 10, 180, 80]], dtype=float)
    fake_probs = np.array([0.99, 0.95], dtype=float)

    with patch.object(engine.mtcnn, "detect", return_value=(fake_boxes, fake_probs)):
        with pytest.raises(FaceAIError) as exc_info:
            engine.extract_single(blank_img)
    assert exc_info.value.error_code == FaceAIErrorCode.MULTIPLE_FACES_DETECTED


def test_enroll_mean_embedding_has_unit_l2_norm(engine: FaceEngine):
    # Giả lập 3 vector đơn vị 512 chiều từ 3 ảnh chụp góc khác nhau
    v1 = torch.zeros(512)
    v1[0] = 1.0
    v2 = torch.zeros(512)
    v2[0], v2[1] = 0.8, 0.6
    v3 = torch.zeros(512)
    v3[0], v3[2] = 0.8, 0.6

    with patch.object(
        engine,
        "extract_single",
        side_effect=[(v1, None), (v2, None), (v3, None)],
    ):
        mean_emb, avg_liveness = engine.extract_mean_for_enroll([b"a", b"b", b"c"])

    assert len(mean_emb) == 512
    assert avg_liveness is None
    l2_norm = math.sqrt(sum(x * x for x in mean_emb))
    assert abs(l2_norm - 1.0) < 1e-5