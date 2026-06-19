import asyncio
import json
from typing import Any, Mapping, Optional

from app.llm.base import LlmProviderStatus


class GeminiLlmClient:
    provider = "gemini"

    def __init__(
        self,
        api_key: Optional[str],
        model: str,
        timeout_seconds: float,
    ) -> None:
        self._api_key = api_key
        self._model = model
        self._timeout_seconds = timeout_seconds

    @property
    def model(self) -> str:
        return self._model

    def status(self) -> LlmProviderStatus:
        return LlmProviderStatus(
            provider=self.provider,
            model=self.model,
            configured=bool(self._api_key),
        )

    async def generate_structured(
        self,
        prompt: str,
        response_schema: Mapping[str, Any],
    ) -> Mapping[str, Any]:
        if not self._api_key:
            raise RuntimeError("Gemini API key is not configured.")

        try:
            from google import genai
            from google.genai import types
        except ImportError as exc:
            raise RuntimeError("google-genai package is not installed.") from exc

        client = genai.Client(api_key=self._api_key)
        response = await asyncio.wait_for(
            client.aio.models.generate_content(
                model=self.model,
                contents=prompt,
                config=types.GenerateContentConfig(
                    response_mime_type="application/json",
                    response_schema=dict(response_schema),
                ),
            ),
            timeout=self._timeout_seconds,
        )
        parsed = getattr(response, "parsed", None)
        if isinstance(parsed, Mapping):
            return parsed
        if parsed is not None and hasattr(parsed, "model_dump"):
            return parsed.model_dump()
        if not response.text:
            return {}

        decoded = json.loads(response.text)
        if not isinstance(decoded, Mapping):
            raise RuntimeError("Gemini returned JSON that is not an object.")
        return decoded
