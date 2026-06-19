from pydantic import BaseModel, Field


class HealthResponse(BaseModel):
    status: str = Field(examples=["UP"])
    service: str
    model: str
    ollama_base_url: str
    ollama_available: bool
