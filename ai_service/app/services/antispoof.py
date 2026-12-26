import os
from collections import OrderedDict
from typing import Optional, Tuple

import numpy as np
import torch
import torch.nn.functional as F
from PIL import Image

from app.models.minifasnet import MiniFASNetV2


def crop_scaled_box(
    pil_img: Image.Image,
    box,
    scale: float = 2.7,
    out_size: Tuple[int, int] = (80, 80),
) -> Image.Image:
    """
    Cắt vùng khuôn mặt mở rộng theo hệ số scale (2.7) để lấy thêm bối cảnh xung quanh
    (viền điện thoại, giấy in...) rồi resize về 80x80 cho MiniFASNetV2.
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

    if nx2 <= nx1 or ny2 <= ny1:
        return pil_img.resize(out_size, Image.BILINEAR)

    cropped = pil_img.crop((nx1, ny1, nx2, ny2))
    return cropped.resize(out_size, Image.BILINEAR)


class PassiveAntiSpoofGate:
    """
    Cổng kiểm tra chống giả mạo thụ động (MiniFASNetV2).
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

    @property
    def ready(self) -> bool:
        return self.model is not None

    def predict_real_prob(self, pil_img: Image.Image, box) -> Optional[float]:
        """
        Dự đoán xác suất khuôn mặt thật (0.0 -> 1.0).
        Chuẩn đầu vào MiniFASNetV2: ảnh 80x80, thứ tự kênh BGR, thang [0..255].
        """
        if not self.ready:
            return None

        face_patch = crop_scaled_box(
            pil_img=pil_img,
            box=box,
            scale=self.scale,
            out_size=self.out_size,
        )
        # Chuyển PIL RGB -> numpy BGR float32 (giữ nguyên thang [0..255]) -> tensor (1, 3, 80, 80)
        rgb_arr = np.asarray(face_patch, dtype=np.float32)
        bgr_arr = rgb_arr[:, :, ::-1].copy()
        tensor = torch.from_numpy(bgr_arr).permute(2, 0, 1).unsqueeze(0).to(self.device)

        with torch.no_grad():
            logits = self.model(tensor)
            probs = F.softmax(logits, dim=1)
            # Trong Silent-Face-Anti-Spoofing (3 lớp): index 1 là lớp khuôn mặt thật (Real)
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
    Khởi tạo PassiveAntiSpoofGate.
    Khi enabled=True và có file trọng số .pth hợp lệ -> nạp MiniFASNetV2.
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

    model = MiniFASNetV2(conv6_kernel=(5, 5), num_classes=3)
    state_dict = torch.load(weight_path, map_location=device, weights_only=False)

    # Xử lý tiền tố "module." nếu file weights được lưu từ nn.DataParallel
    first_key = next(iter(state_dict))
    if first_key.startswith("module."):
        cleaned = OrderedDict((k[7:], v) for k, v in state_dict.items())
        model.load_state_dict(cleaned)
    else:
        model.load_state_dict(state_dict)

    print(f"[AntiSpoof] Đã nạp thành công MiniFASNetV2 từ '{weight_path}' (threshold={real_threshold}).")
    return PassiveAntiSpoofGate(
        device=device,
        model=model,
        scale=scale,
        real_threshold=real_threshold,
    )