from fastapi.testclient import TestClient

from app.main import app


def test_health_returns_service_status():
    client = TestClient(app)

    response = client.get("/health")

    assert response.status_code == 200
    body = response.json()
    assert body["status"] == "UP"
    assert body["service"] == "drumlink-matching-ai-service"
    assert body["model"] == "gemma4:e4b"
    assert body["ollama_base_url"] == "http://localhost:11434"
    assert body["ollama_available"] is False
