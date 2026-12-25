from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """
    Lớp quản lý cấu hình của Python AI Service.
    Tự động đọc từ file .env; nếu thiếu sẽ dùng giá trị mặc định khớp bản gốc.
    """

    INTERNAL_API_KEY: str = "face-attendance-internal-secret-2026"
    MIN_FACE_PROB: float = 0.90

    ANTI_SPOOF_ENABLED: bool = False
    FAS_WEIGHT_PATH: str = "weights/2.7_80x80_MiniFASNetV2.pth"
    FAS_SCALE: float = 2.7
    FAS_REAL_THRESHOLD: float = 0.50

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
    )


settings = Settings()