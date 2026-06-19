from fastapi import FastAPI

from app.config import get_settings
from app.schemas import HealthResponse


app = FastAPI(
    title="DrumLink Matching AI Service",
    version="0.1.0",
    description="Local AI-assisted drummer matching service for DrumLink.",
)


@app.get("/health", response_model=HealthResponse)
def health() -> HealthResponse:
    settings = get_settings()
    return HealthResponse(
        status="UP",
        service=settings.service_name,
        model=settings.ollama_model,
        ollama_base_url=settings.ollama_base_url,
        ollama_available=False,
    )
