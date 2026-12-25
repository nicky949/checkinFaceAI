import io
from contextlib import contextmanager
from typing import List, Optional, Tuple

import torch
import torch.nn.functional as F
from facenet_pytorch import InceptionResnetV1, MTCNN
from PIL import Image, ImageOps, UnidentifiedImageError

from app.core.config import settings
from app.core.exceptions import FaceAIError, FaceAIErrorCode
from app.services.antispoof import load_antispoof_gate

@contextmanager
def _allow_legacy_torch_load():
    """
    Từ PyTorch 2.6+, torch.load mặc định weights_only=True.
    Các file trọng số của facenet-pytorch (MTCNN) được lưu ở định dạng cũ
    nên cần tạm thời cho phép weights_only=False chỉ trong lúc nạp model,
    sau đó khôi phục lại torch.load gốc ngay lập tức.
    """
    original_load = torch.load

    def _patched_load(*args, **kwargs):
        kwargs.setdefault("weights_only", False)
        return original_load(*args, **kwargs)

    torch.load = _patched_load
    try:
        yield
    finally:
        torch.load = original_load


class FaceEngine:
    """
    Lõi xử lý AI nhận diện khuôn mặt (Stateless).
    Quản lý vòng đời các model MTCNN, InceptionResnetV1 và PassiveAntiSpoofGate.
    Chỉ khởi tạo 1 lần duy nhất khi FastAPI server bật lên.
    """

    def __init__(self) -> None:
        # 1. Tự động chọn GPU (cuda:0) nếu có, ngược lại chạy trên CPU
        self.device = torch.device("cuda:0" if torch.cuda.is_available() else "cpu")

        # 2. Đọc ngưỡng tin cậy phát hiện khuôn mặt từ file cấu hình (.env)
        self.min_face_prob: float = settings.MIN_FACE_PROB

        # 3 & 4. Khởi tạo MTCNN và InceptionResnetV1 (giữ nguyên tham số từ bản gốc)
        with _allow_legacy_torch_load():
            self.mtcnn = MTCNN(
                image_size=160,
                margin=20,
                keep_all=True,
                device=self.device,
            )

            self.resnet = (
                InceptionResnetV1(pretrained="vggface2")
                .eval()
                .to(self.device)
            )

        # 5. Khởi tạo cổng Anti-Spoofing theo cấu hình trong .env
        self.fas_gate = load_antispoof_gate(
            device=self.device,
            enabled=settings.ANTI_SPOOF_ENABLED,
            weight_path=settings.FAS_WEIGHT_PATH,
            scale=settings.FAS_SCALE,
            real_threshold=settings.FAS_REAL_THRESHOLD,
        )

    @property
    def anti_spoof_enabled(self) -> bool:
        """Cho biết Anti-Spoof có đang thực sự hoạt động hay không."""
        return self.fas_gate.ready

    @property
    def device_name(self) -> str:
        """Trả về tên thiết bị dạng chuỗi ('cpu' hoặc 'cuda:0') cho API /health."""
        return str(self.device)

    def load_image_from_bytes(self, image_bytes: bytes) -> Image.Image:
        """
        Đọc ảnh từ luồng bytes trên RAM (không ghi file xuống ổ cứng),
        tự động chỉnh hướng xoay EXIF và chuyển về hệ màu chuẩn RGB.
        Nếu dữ liệu rỗng hoặc không phải ảnh hợp lệ -> ném FaceAIError(INVALID_IMAGE).
        """
        if not image_bytes:
            raise FaceAIError(
                FaceAIErrorCode.INVALID_IMAGE,
                "Dữ liệu ảnh rỗng. Vui lòng gửi tệp ảnh hợp lệ.",
            )

        try:
            with Image.open(io.BytesIO(image_bytes)) as img:
                transposed = ImageOps.exif_transpose(img)
                return transposed.convert("RGB")
        except (UnidentifiedImageError, OSError, ValueError) as exc:
            raise FaceAIError(
                FaceAIErrorCode.INVALID_IMAGE,
                "Không thể đọc tệp ảnh. Vui lòng gửi ảnh định dạng JPEG hoặc PNG hợp lệ.",
            ) from exc


    def extract_single(
        self, image_bytes: bytes
    ) -> Tuple[torch.Tensor, Optional[float]]:
        """
        Trích xuất vector embedding 512 chiều (đã chuẩn hóa L2) từ 1 ảnh (bytes).
        Phục vụ cho Check-in / Check-out và làm bước con cho đăng ký 3 ảnh.
        Trả về: (embedding_tensor_512, liveness_score hoặc None).
        """
        # Bước 1: Đọc ảnh RGB trên RAM
        img = self.load_image_from_bytes(image_bytes)

        # Bước 2: Phát hiện khuôn mặt và lọc theo ngưỡng MIN_FACE_PROB (0.90)
        boxes, probs = self.mtcnn.detect(img)
        valid_boxes = []
        if boxes is not None and probs is not None:
            for box, prob in zip(boxes, probs):
                if prob is not None and float(prob) >= self.min_face_prob:
                    valid_boxes.append(box)

        # Bước 3: Kiểm tra số lượng khuôn mặt hợp lệ (chỉ chấp nhận đúng 1 mặt)
        if len(valid_boxes) == 0:
            raise FaceAIError(
                FaceAIErrorCode.NO_FACE_DETECTED,
                "Không phát hiện khuôn mặt rõ nét trong ảnh. Vui lòng nhìn thẳng vào camera.",
            )
        if len(valid_boxes) > 1:
            raise FaceAIError(
                FaceAIErrorCode.MULTIPLE_FACES_DETECTED,
                f"Phát hiện {len(valid_boxes)} khuôn mặt trong ảnh. Vui lòng chỉ để 1 người trong khung hình.",
            )

        box = valid_boxes[0]

        # Bước 4: Kiểm tra Anti-Spoofing (chỉ chạy khi fas_gate.ready == True)
        liveness_score: Optional[float] = None
        if self.fas_gate.ready:
            liveness_score = self.fas_gate.predict_real_prob(img, box)
            if (
                liveness_score is not None
                and liveness_score < self.fas_gate.real_threshold
            ):
                raise FaceAIError(
                    FaceAIErrorCode.SPOOF_DETECTED,
                    "Phát hiện dấu hiệu giả mạo khuôn mặt. Vui lòng sử dụng khuôn mặt thật.",
                )

        # Bước 5: Cắt và căn chỉnh vùng khuôn mặt về 160x160 trên RAM
        faces = self.mtcnn.extract(img, [box], save_path=None)
        if faces is None:
            raise FaceAIError(
                FaceAIErrorCode.EXTRACT_FAILED,
                "Không thể trích xuất vùng khuôn mặt từ ảnh.",
            )

        # Đảm bảo tensor luôn có 4 chiều (batch=1, C=3, H=160, W=160)
        if faces.ndim == 3:
            faces = faces.unsqueeze(0)
        faces = faces.to(self.device)

        # Bước 6: Trích xuất vector 512 chiều bằng InceptionResnetV1 và chuẩn hóa L2
        with torch.no_grad():
            emb = self.resnet(faces)
            emb = F.normalize(emb, p=2, dim=1)[0].cpu()

        return emb, liveness_score

    def extract_mean_for_enroll(
        self, images_bytes: List[bytes]
    ) -> Tuple[List[float], Optional[float]]:
        """
        Trích xuất 1 mean embedding 512 chiều (đã chuẩn hóa L2) từ đúng 3 ảnh đăng ký.
        Trả về: (list 512 số thực float, trung bình liveness_score hoặc None).
        """
        # Bước 1: Bắt buộc đúng 3 ảnh theo quy ước hệ thống
        if not images_bytes or len(images_bytes) != 3:
            count = len(images_bytes) if images_bytes else 0
            raise FaceAIError(
                FaceAIErrorCode.INVALID_IMAGE,
                f"Đăng ký khuôn mặt yêu cầu đúng 3 ảnh, nhưng nhận được {count} ảnh.",
            )

        embs: List[torch.Tensor] = []
        liveness_scores: List[float] = []

        # Bước 2: Lần lượt trích xuất từng ảnh; nếu ảnh thứ i lỗi thì báo rõ vị trí
        for idx, img_bytes in enumerate(images_bytes, start=1):
            try:
                emb, liveness = self.extract_single(img_bytes)
            except FaceAIError as exc:
                raise FaceAIError(
                    exc.error_code,
                    f"Ảnh thứ {idx}: {exc.message}",
                ) from exc

            embs.append(emb)
            if liveness is not None:
                liveness_scores.append(liveness)

        # Bước 3: Tính trung bình 3 vector rồi chuẩn hóa L2 lại giống hệt bản gốc
        mean_emb = F.normalize(torch.stack(embs).mean(dim=0), p=2, dim=0)

        avg_liveness: Optional[float] = (
            sum(liveness_scores) / len(liveness_scores)
            if liveness_scores
            else None
        )

        # Bước 4: Chuyển tensor sang list[float] để sẵn sàng trả JSON ở P2-T5
        return mean_emb.tolist(), avg_liveness

        