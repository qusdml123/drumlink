from fastapi.testclient import TestClient

from app.llm import LlmProviderStatus
from app.main import app


def test_health_returns_service_status(monkeypatch):
    class FakeLlmClient:
        def status(self):
            return LlmProviderStatus(
                provider="gemini",
                model="gemini-3.5-flash",
                configured=False,
            )

    monkeypatch.setattr("app.main.create_llm_client", lambda settings: FakeLlmClient())
    client = TestClient(app)

    response = client.get("/health")

    assert response.status_code == 200
    body = response.json()
    assert body["status"] == "UP"
    assert body["service"] == "drumlink-matching-ai-service"
    assert body["llm_provider"] == "gemini"
    assert body["model"] == "gemini-3.5-flash"
    assert body["llm_configured"] is False
