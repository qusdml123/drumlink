# DrumLink Matching AI Service

DrumLink의 LLM provider 추상화, Gemini API, RAG, LangGraph 기반 드러머 매칭을 담당할 Python sidecar 서비스입니다.

현재 단계:

- Step 1 프로젝트 골격 완료
- Step 2 fallback scoring 완료
- Step 3 샘플 매칭 API 완료
- Step 4 LLM provider 추상화 완료
- Step 5 LLM JSON scoring 연결 완료
- Step 6 in-memory keyword RAG v1 완료
- Step 7 LangGraph workflow 구조화 완료
- Step 8 Spring Boot 연동 계약/백엔드 client 준비 완료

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
MATCHING_AI_LLM_PROVIDER=gemini
MATCHING_AI_GEMINI_API_KEY=your-api-key
MATCHING_AI_GEMINI_MODEL=gemini-3.5-flash
```

Gemini quota를 다 썼거나 외부 API 없이 테스트하려면 Ollama 로컬 LLM으로 전환합니다.

macOS 로컬 설치 예시:

```bash
brew install ollama
brew services start ollama
ollama pull gemma3:4b
ollama list
```

matching-ai-service를 호스트에서 직접 실행한다면 provider와 로컬 모델 설정만 바꿉니다.

```env
MATCHING_AI_LLM_PROVIDER=ollama
MATCHING_AI_OLLAMA_BASE_URL=http://localhost:11434
MATCHING_AI_OLLAMA_MODEL=gemma3:4b
MATCHING_AI_LLM_TIMEOUT_SECONDS=60
```

matching-ai-service를 Docker Compose 컨테이너로 실행하고 Ollama는 호스트 머신에서 실행한다면 컨테이너 안의 `localhost`는 컨테이너 자신을 가리키므로 다음처럼 설정합니다.

```env
MATCHING_AI_LLM_PROVIDER=ollama
MATCHING_AI_OLLAMA_BASE_URL=http://host.docker.internal:11434
MATCHING_AI_OLLAMA_MODEL=gemma3:4b
MATCHING_AI_LLM_TIMEOUT_SECONDS=60
```

## Test

```bash
pytest
```

현재 테스트 범위:

- `/health`
- LLM provider factory
- LLM JSON scoring merge
- LLM 실패 시 fallback 유지
- in-memory keyword RAG
- retrieved evidence 응답 포함
- LangGraph workflow node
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
  "llm_provider": "ollama",
  "model": "gemma3:4b",
  "llm_configured": true
}
```

## Recruitment Match API

현재 `/matches/recruit`는 먼저 fallback rule score를 계산한 뒤, `use_llm=true`이고 provider가 설정되어 있으면 LLM JSON scoring을 시도합니다.
LLM provider가 없거나 호출/검증이 실패하면 fallback 결과를 그대로 반환합니다.
`use_rag=true`이면 후보 프로필/관련 게시글에서 keyword retrieval을 수행하고, 결과를 `retrieved_evidence`와 LLM prompt에 포함합니다.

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

현재 RAG v1:

- 별도 vector DB 없이 in-memory keyword retrieval 사용
- 검색 대상: 후보 프로필 요약, 후보 관련 PR/공연 게시글
- 검색 결과: 후보별 최대 2개 evidence
- 추후 Chroma 또는 PostgreSQL pgvector로 교체할 수 있도록 retriever를 분리

현재 LangGraph workflow:

```text
route_recruitment_status
  -> handle_closed_recruitment 또는 calculate_rule_scores
  -> retrieve_evidence
  -> score_with_llm
  -> build_response
```

Spring Boot 연동:

- Backend endpoint: `GET /api/recruits/{recruitPostId}/matches`
- Backend endpoint authentication: 로그인 필요
- Backend -> AI service: `POST /matches/recruit`
- Local/one-EC2 default AI service URL: `http://localhost:8090`
- AI service unavailable: Spring Boot backend fallback matching 사용

Docker Compose 배포:

- 단일 EC2 배포 문서: `documents/single-ec2-docker-deployment-ko.md`
- Container URL: `http://matching-ai-service:8090`
- External port: 열지 않음. Spring Boot 내부 호출만 허용
