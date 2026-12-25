import os
from typing import Optional, Tuple

import torch
import torch.nn.functional as F
from PIL import Image
from torchvision import transforms


def crop_scaled_box(
    pil_img: Image.Image,
    box,
    scale: float = 2.7,
    out_size: Tuple[int, int] = (80, 80),
) -> Image.Image:
    """
    Cắt vùng khuôn mặt mở rộng theo hệ số scale (mặc định 2.7) để lấy thêm
    bối cảnh xung quanh khuôn mặt (viền điện thoại, giấy in...) phục vụ Anti-Spoof,
    sau đó resize về kích thước out_size (mặc định 80x80).
    """
    img_w, img_h = pil_img.size
    x1, y1, x2, y2 = [float(v) for v in box]

    box_w = max(1.0, x2 - x1)
    box_h = max(1.0, y2 - y1)
    center_x = (x1 + x2) / 2.0
    center_y = (y1 + y2) / 2.0

    new_w = box_w * scale
    new_h = box_h * scale

    nx1 = max(0, int(round(center_x - new_w / 2.0)))
    ny1 = max(0, int(round(center_y - new_h / 2.0)))
    nx2 = min(img_w, int(round(center_x + new_w / 2.0)))
    ny2 = min(img_h, int(round(center_y + new_h / 2.0)))

    # Đảm bảo vùng cắt hợp lệ ngay cả khi box ở sát mép ảnh
    if nx2 <= nx1 or ny2 <= ny1:
        return pil_img.resize(out_size, Image.BILINEAR)

    cropped = pil_img.crop((nx1, ny1, nx2, ny2))
    return cropped.resize(out_size, Image.BILINEAR)


class PassiveAntiSpoofGate:
    """
    Cổng kiểm tra chống giả mạo thụ động (Passive Anti-Spoofing).
    - Khi model=None (mặc định ở Phase 2-6): thuộc tính ready = False, hệ thống bỏ qua bước check spoof.
    - Khi đã nạp model MiniFASNetV2 (Phase 7): ready = True, tính xác suất mặt thật (liveness_score).
    """

    def __init__(
        self,
        device: torch.device,
        model: Optional[torch.nn.Module] = None,
        scale: float = 2.7,
        out_size: Tuple[int, int] = (80, 80),
        real_threshold: float = 0.50,
    ) -> None:
        self.device = device
        self.model = model.eval().to(device) if model is not None else None
        self.scale = scale
        self.out_size = out_size
        self.real_threshold = real_threshold
        self.transform = transforms.Compose([transforms.ToTensor()])

    @property
    def ready(self) -> bool:
        """Trả về True nếu model Anti-Spoof đã được nạp và sẵn sàng suy luận."""
        return self.model is not None

    def predict_real_prob(self, pil_img: Image.Image, box) -> Optional[float]:
        """
        Dự đoán xác suất khuôn mặt thật (0.0 -> 1.0).
        Trả về None nếu Anti-Spoof chưa được bật (ready == False).
        """
        if not self.ready:
            return None

        face_patch = crop_scaled_box(
            pil_img=pil_img,
            box=box,
            scale=self.scale,
            out_size=self.out_size,
        )
        tensor = self.transform(face_patch).unsqueeze(0).to(self.device)

        with torch.no_grad():
            logits = self.model(tensor)
            probs = F.softmax(logits, dim=1)
            # Lớp 1 thường là nhãn mặt thật (real) trong MiniFASNetV2
            real_prob = float(probs[0, 1].item())

        return real_prob


def load_antispoof_gate(
    device: torch.device,
    enabled: bool = False,
    weight_path: str = "",
    scale: float = 2.7,
    real_threshold: float = 0.50,
) -> PassiveAntiSpoofGate:
    """
    Khởi tạo PassiveAntiSpoofGate dựa trên cấu hình.
    Trong Phase 2-6 (ANTI_SPOOF_ENABLED=False), luôn trả về gate với model=None.
    """
    if not enabled:
        return PassiveAntiSpoofGate(
            device=device,
            model=None,
            scale=scale,
            real_threshold=real_threshold,
        )

    if not weight_path or not os.path.isfile(weight_path):
        print(
            f"[AntiSpoof] Cảnh báo: Không tìm thấy file weights tại '{weight_path}'. "
            "Tạm tắt Anti-Spoof."
        )
        return PassiveAntiSpoofGate(
            device=device,
            model=None,
            scale=scale,
            real_threshold=real_threshold,
        )

    # Phase 7 sẽ bổ sung nạp kiến trúc MiniFASNetV2 và trọng số .pth tại đây
    print(
        "[AntiSpoof] Chưa nạp kiến trúc MiniFASNetV2 (để dành Phase 7). "
        "Tạm tắt Anti-Spoof."
    )
    return PassiveAntiSpoofGate(
        device=device,
        model=None,
        scale=scale,
        real_threshold=real_threshold,
    )