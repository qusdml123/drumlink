from typing import Any, Mapping

from app.config import Settings
from app.llm.base import LlmClient, LlmProviderStatus
from app.llm.gemini import GeminiLlmClient
from app.llm.ollama import OllamaLlmClient


class UnsupportedLlmClient:
    def __init__(self, provider: str) -> None:
        self.provider = provider

    @property
    def model(self) -> str:
        return ""

    def status(self) -> LlmProviderStatus:
        return LlmProviderStatus(
            provider=self.provider,
            model=self.model,
            configured=False,
        )

    async def generate_structured(
        self,
        prompt: str,
        response_schema: Mapping[str, Any],
    ) -> Mapping[str, Any]:
        raise RuntimeError(f"Unsupported LLM provider: {self.provider}")


def create_llm_client(settings: Settings) -> LlmClient:
    provider = settings.llm_provider.strip().lower()

    if provider == "gemini":
        return GeminiLlmClient(
            api_key=settings.gemini_api_key,
            model=settings.gemini_model,
            timeout_seconds=settings.llm_timeout_seconds,
        )

    if provider == "ollama":
        return OllamaLlmClient(
            base_url=settings.ollama_base_url,
            model=settings.ollama_model,
            timeout_seconds=settings.llm_timeout_seconds,
        )

    return UnsupportedLlmClient(provider=provider)
