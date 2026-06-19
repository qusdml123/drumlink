from functools import lru_cache
from typing import Optional

from pydantic import Field
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    service_name: str = "drumlink-matching-ai-service"
    llm_provider: str = Field(default="gemini")
    gemini_api_key: Optional[str] = Field(default=None)
    gemini_model: str = Field(default="gemini-3.5-flash")
    ollama_base_url: str = Field(default="http://localhost:11434")
    ollama_model: str = Field(default="gemma3:4b")
    llm_timeout_seconds: float = Field(default=30.0, ge=0.1)

    model_config = SettingsConfigDict(
        env_file=".env",
        env_prefix="MATCHING_AI_",
        extra="ignore",
    )


@lru_cache
def get_settings() -> Settings:
    return Settings()
