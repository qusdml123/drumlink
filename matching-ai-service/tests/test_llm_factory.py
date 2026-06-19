from app.config import Settings
from app.llm import create_llm_client


def test_create_gemini_llm_client_from_settings():
    settings = Settings(
        llm_provider="gemini",
        gemini_api_key="test-key",
        gemini_model="gemini-test-model",
    )

    status = create_llm_client(settings).status()

    assert status.provider == "gemini"
    assert status.model == "gemini-test-model"
    assert status.configured is True


def test_create_ollama_llm_client_from_settings():
    settings = Settings(
        llm_provider="ollama",
        ollama_base_url="http://localhost:11434",
        ollama_model="local-test-model",
    )

    status = create_llm_client(settings).status()

    assert status.provider == "ollama"
    assert status.model == "local-test-model"
    assert status.configured is True


def test_create_unsupported_llm_client_from_settings():
    settings = Settings(llm_provider="unknown")

    status = create_llm_client(settings).status()

    assert status.provider == "unknown"
    assert status.model == ""
    assert status.configured is False
