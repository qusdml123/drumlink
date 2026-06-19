# DrumLink Matching AI Service

DrumLink의 Gemini API/RAG/LangGraph 기반 드러머 매칭을 담당할 Python sidecar 서비스입니다.

현재 단계:

- Step 1 프로젝트 골격 완료
- Step 2 fallback scoring 완료
- Step 3 샘플 매칭 API 완료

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

`.env`에 발급받은 Gemini API key를 설정합니다.

```env
MATCHING_AI_GEMINI_API_KEY=your-api-key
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
  "llm_provider": "gemini",
  "model": "gemini-3.5-flash",
  "gemini_configured": false
}
```

## Recruitment Match API

현재 `/matches/recruit`는 LLM/RAG 없이 fallback rule score만 사용합니다.

```bash
curl -X POST http://localhost:8090/matches/recruit \
  -H "Content-Type: application/json" \
  -d @sample_request_recruit_match.json
```

현재 scoring 규칙:

- 지역 일치: `+30`
- 장르 일치: `+30`
- 합주 요일 일치: `+20`
- 경력 조건 충족: `+20`
