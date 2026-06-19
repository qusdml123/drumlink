from fastapi.testclient import TestClient

from app.main import app


def test_health_returns_service_status():
    client = TestClient(app)

    response = client.get("/health")

    assert response.status_code == 200
    body = response.json()
    assert body["status"] == "UP"
    assert body["service"] == "drumlink-matching-ai-service"
    assert body["llm_provider"] == "gemini"
    assert body["model"] == "gemini-3.5-flash"
    assert body["gemini_configured"] is False
