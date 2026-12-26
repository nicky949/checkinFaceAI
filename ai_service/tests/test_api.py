import io

import pytest
from fastapi.testclient import TestClient
from PIL import Image

from app.core.config import settings
from app.main import app


@pytest.fixture(scope="module")
def client():
    # Khối "with" bắt buộc để kích hoạt lifespan (nạp FaceEngine 1 lần)
    with TestClient(app) as test_client:
        yield test_client


def make_blank_jpeg() -> bytes:
    buf = io.BytesIO()
    Image.new("RGB", (200, 200), (140, 140, 140)).save(buf, format="JPEG")
    return buf.getvalue()


def test_health_endpoint_returns_up(client: TestClient):
    res = client.get("/api/ai/health")
    assert res.status_code == 200
    body = res.json()
    assert body["status"] == "UP"
    assert body["antiSpoofEnabled"] is False


def test_extract_without_api_key_returns_401(client: TestClient):
    res = client.post(
        "/api/ai/extract",
        files={"file": ("test.jpg", make_blank_jpeg(), "image/jpeg")},
    )
    assert res.status_code == 401
    body = res.json()
    assert body["success"] is False
    assert body["errorCode"] == "UNAUTHORIZED_INTERNAL"


def test_extract_invalid_file_returns_422(client: TestClient):
    res = client.post(
        "/api/ai/extract",
        headers={"X-Internal-Api-Key": settings.INTERNAL_API_KEY},
        files={"file": ("fake.txt", b"not an image", "text/plain")},
    )
    assert res.status_code == 422
    body = res.json()
    assert body["success"] is False
    assert body["errorCode"] == "INVALID_IMAGE"


def test_extract_no_face_returns_422(client: TestClient):
    res = client.post(
        "/api/ai/extract",
        headers={"X-Internal-Api-Key": settings.INTERNAL_API_KEY},
        files={"file": ("blank.jpg", make_blank_jpeg(), "image/jpeg")},
    )
    assert res.status_code == 422
    body = res.json()
    assert body["success"] is False
    assert body["errorCode"] == "NO_FACE_DETECTED"