import json
from typing import Any, Mapping

import httpx

from app.llm.base import LlmProviderStatus


class OllamaLlmClient:
    provider = "ollama"

    def __init__(
        self,
        base_url: str,
        model: str,
        timeout_seconds: float,
    ) -> None:
        self._base_url = base_url.rstrip("/")
        self._model = model
        self._timeout_seconds = timeout_seconds

    @property
    def model(self) -> str:
        return self._model

    def status(self) -> LlmProviderStatus:
        return LlmProviderStatus(
            provider=self.provider,
            model=self.model,
            configured=bool(self._base_url and self._model),
        )

    async def generate_structured(
        self,
        prompt: str,
        response_schema: Mapping[str, Any],
    ) -> Mapping[str, Any]:
        if not self._base_url or not self._model:
            raise RuntimeError("Ollama base URL or model is not configured.")

        payload = {
            "model": self.model,
            "prompt": prompt,
            "stream": False,
            "format": "json",
            "options": {
                "temperature": 0,
            },
        }
        async with httpx.AsyncClient(timeout=self._timeout_seconds) as client:
            response = await client.post(f"{self._base_url}/api/generate", json=payload)
            response.raise_for_status()

        raw_text = response.json().get("response", "")
        if not raw_text:
            return {}
        decoded = json.loads(raw_text)
        if not isinstance(decoded, Mapping):
            raise RuntimeError("Ollama returned JSON that is not an object.")
        return decoded
