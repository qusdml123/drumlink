# DrumLink Matching AI Service

DrumLink의 LLM/RAG/LangGraph 기반 드러머 매칭을 담당할 Python sidecar 서비스입니다.

현재 단계:

- Step 1 프로젝트 골격 완료
- Step 2 fallback scoring 완료

## Local Setup

```bash
cd matching-ai-service
python3 -m venv .venv
source .venv/bin/activate
python -m pip install --upgrade pip
python -m pip install -e ".[dev]"
```

## Run

```bash
uvicorn app.main:app --reload --port 8090
```

Optional local environment file:

```bash
cp .env.example .env
```

## Test

```bash
pytest
```

현재 테스트 범위:

- `/health`
- fallback rule score
- fallback reasons/risks/missing information
- match result sorting

## Health Check

```bash
curl http://localhost:8090/health
```

Expected response:

```json
{
  "status": "UP",
  "service": "drumlink-matching-ai-service",
  "model": "gemma4:e4b",
  "ollama_base_url": "http://localhost:11434",
  "ollama_available": false
}
```
