from functools import lru_cache

from pydantic import Field
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    service_name: str = "drumlink-matching-ai-service"
    ollama_base_url: str = Field(default="http://localhost:11434")
    ollama_model: str = Field(default="gemma4:e4b")
    ollama_timeout_seconds: float = Field(default=10.0, ge=0.1)

    model_config = SettingsConfigDict(
        env_file=".env",
        env_prefix="MATCHING_AI_",
        extra="ignore",
    )


@lru_cache
def get_settings() -> Settings:
    return Settings()
