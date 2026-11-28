import os
from dataclasses import dataclass


@dataclass(frozen=True)
class Settings:
    api_key: str
    db_host: str
    db_port: int
    db_name: str
    db_user: str
    db_password: str
    gemini_key: str
    gemini_model: str
    gemini_max: int


def load_settings() -> Settings:
    key = os.getenv("AI_SERVICE_API_KEY", "")
    if len(key) < 16:
        raise RuntimeError("AI_SERVICE_API_KEY must be set (at least 16 characters). It must match the backend's EDUSYNAPSE_AI_API_KEY.")
    return Settings(
        api_key=key,
        db_host=os.getenv("AI_DB_HOST", "localhost"),
        db_port=int(os.getenv("AI_DB_PORT", "3306")),
        db_name=os.getenv("AI_DB_NAME", "edusynapse_db"),
        db_user=os.getenv("AI_DB_USER", "root"),
        db_password=os.getenv("AI_DB_PASSWORD", ""),
        gemini_key=os.getenv("GEMINI_API_KEY", ""),
        gemini_model=os.getenv("GEMINI_MODEL", "gemini-2.0-flash"),
        gemini_max=int(os.getenv("GEMINI_MAX_EXPLANATIONS", "8")),
    )
