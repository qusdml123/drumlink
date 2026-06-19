from dataclasses import dataclass
from typing import Any, Mapping, Protocol


@dataclass(frozen=True)
class LlmProviderStatus:
    provider: str
    model: str
    configured: bool


class LlmClient(Protocol):
    @property
    def provider(self) -> str:
        ...

    @property
    def model(self) -> str:
        ...

    def status(self) -> LlmProviderStatus:
        ...

    async def generate_structured(
        self,
        prompt: str,
        response_schema: Mapping[str, Any],
    ) -> Mapping[str, Any]:
        ...
