# DrumLink AI 매칭 서비스 개발 문서

최종 작성일: 2026-06-19

이 문서는 `matching-ai-service`의 기술 설계와 개발 계획을 설명합니다.
이 서비스는 Python 기반 FastAPI sidecar로 만들고, LangGraph, RAG, Gemini API를 사용합니다.
LLM 호출부는 provider 추상화를 둬서 추후 Ollama 같은 로컬 LLM으로 교체할 수 있게 유지합니다.

## 1. 서비스 역할

`matching-ai-service`는 Spring Boot 백엔드가 전달한 모집글과 후보 드러머 프로필 JSON을 받아
AI-assisted matching 결과를 반환합니다.

핵심 책임:

* 입력 JSON 검증
* 후보별 rule score 계산
* 후보별 RAG context 검색
* LangGraph workflow 실행
* LLM provider 추상화를 통한 Gemini API 호출
* LLM 응답 JSON 검증
* 실패 시 fallback 결과 생성
* Spring Boot가 사용하기 쉬운 응답 JSON 반환

하지 않는 일:

* 사용자 인증/인가
* 직접 Kakao 로그인 처리
* 직접 PostgreSQL 조회
* 원본 DrumLink DB write
* 운영 서버에서 자체 LLM 장기 실행

## 2. 로컬 개발 환경

목표 로컬 환경:

```text
MacBook M4 Pro
Memory 24GB
Gemini API key
Python 3.12 이상 권장
```

Gemini API 설정 예시:

```bash
cp .env.example .env
# .env에 MATCHING_AI_GEMINI_API_KEY 설정
uvicorn app.main:app --reload --port 8090
```

초기 개발에서는 `gemini-3.5-flash`를 기본 모델로 사용합니다.
모델명은 Gemini API 공식 model list를 기준으로 환경 변수에서 교체 가능하게 둡니다.

## 3. 권장 폴더 구조

초기 구현 후 목표 구조:

```text
matching-ai-service/
├── pyproject.toml
├── README.md
├── PRODUCT_PLAN_KO.md
├── DEVELOPMENT_GUIDE_KO.md
├── app/
│   ├── __init__.py
│   ├── main.py
│   ├── config.py
│   ├── schemas.py
│   ├── graph/
│   │   ├── state.py
│   │   ├── nodes.py
│   │   └── workflow.py
│   ├── llm/
│   │   ├── base.py
│   │   ├── factory.py
│   │   ├── gemini.py
│   │   └── ollama.py
│   ├── rag.py
│   ├── scoring.py
│   ├── prompts.py
│   ├── sample_data.py
│   └── errors.py
└── tests/
    ├── test_scoring.py
    ├── test_schemas.py
    ├── test_graph.py
    └── test_match_api.py
```

각 파일 역할:

| 파일 | 역할 |
| --- | --- |
| `main.py` | FastAPI 앱과 HTTP endpoint |
| `config.py` | 환경 변수, provider, Gemini/Ollama 모델명 |
| `schemas.py` | Pydantic request/response schema |
| `graph/` | LangGraph state, node, workflow 정의 |
| `llm/` | 공통 LLM client 인터페이스와 provider 구현체 |
| `rag.py` | 문서 chunking, embedding, retrieval |
| `scoring.py` | deterministic fallback score |
| `prompts.py` | LLM system/user prompt |
| `sample_data.py` | 로컬 PoC용 샘플 모집글/프로필 |
| `errors.py` | 커스텀 예외와 fallback error mapping |

## 4. 의존성 후보

초기 Python 의존성 후보:

```toml
[project]
dependencies = [
  "fastapi",
  "uvicorn[standard]",
  "pydantic",
  "pydantic-settings",
  "httpx",
  "google-genai",
  "langgraph",
  "langchain-core",
  "chromadb",
  "pytest",
]
```

초기에는 Chroma를 쓰되, 너무 무겁게 느껴지면 in-memory retrieval 또는 SQLite 기반 저장으로 낮춰도 됩니다.

Gemini API 호출은 우선 Google 공식 Gen AI SDK인 `google-genai`를 사용합니다.
LangGraph는 workflow orchestration을 담당하고, provider별 client는 `app/llm/` 안에 감춥니다.
workflow, RAG, matching scoring 코드는 `GeminiLlmClient`나 `OllamaLlmClient`를 직접 import하지 않고 factory가 반환한 공통 client만 사용합니다.

## 4.1 Gemini API Key 관리

Gemini API key는 절대 Git에 커밋하지 않습니다.

로컬 설정:

```bash
cd matching-ai-service
cp .env.example .env
```

`.env` 예시:

```env
MATCHING_AI_LLM_PROVIDER=gemini
MATCHING_AI_GEMINI_API_KEY=발급받은_API_KEY
MATCHING_AI_GEMINI_MODEL=gemini-3.5-flash
MATCHING_AI_OLLAMA_BASE_URL=http://localhost:11434
MATCHING_AI_OLLAMA_MODEL=gemma3:4b
MATCHING_AI_LLM_TIMEOUT_SECONDS=30
```

주의:

* `.env`는 Git에 올리지 않습니다.
* `.env.example`에는 실제 key를 넣지 않습니다.
* 로그에 API key를 출력하지 않습니다.
* `/health`는 provider 설정 여부만 `llm_configured`로 알려주고 key 값은 노출하지 않습니다.

로컬 LLM 전환 예시:

```env
MATCHING_AI_LLM_PROVIDER=ollama
MATCHING_AI_OLLAMA_BASE_URL=http://localhost:11434
MATCHING_AI_OLLAMA_MODEL=gemma3:4b
```

이 경우 LangGraph/RAG 코드는 그대로 두고 `app/llm/ollama.py` 구현만 사용합니다.

## 5. 실행 방식

로컬 실행 목표:

```bash
cd matching-ai-service
uv sync
uvicorn app.main:app --reload --port 8090
```

`uv`를 쓰지 않을 경우:

```bash
cd matching-ai-service
python -m venv .venv
source .venv/bin/activate
pip install -e ".[dev]"
uvicorn app.main:app --reload --port 8090
```

초기 health check:

```bash
curl http://localhost:8090/health
```

예상 응답:

```json
{
  "status": "UP",
  "service": "drumlink-matching-ai-service",
  "llm_provider": "gemini",
  "model": "gemini-3.5-flash"
}
```

## 6. API 설계

### 6.1 Health API

```http
GET /health
```

응답:

```json
{
  "status": "UP",
  "service": "drumlink-matching-ai-service",
  "llm_provider": "gemini",
  "model": "gemini-3.5-flash",
  "llm_configured": true
}
```

### 6.2 Recruitment Matching API

```http
POST /matches/recruit
```

Spring Boot가 호출하는 내부 API입니다.

요청 예시:

```json
{
  "requestId": "recruit-1-20260619-001",
  "recruitPost": {
    "postId": 1,
    "title": "서울 POP/ROCK 밴드 드러머 모집",
    "content": "라이브 경험이 있고 클릭 연습에 익숙한 분을 찾습니다.",
    "bandName": "Sunday Drive",
    "genre": "ROCK",
    "region": "서울",
    "requiredCareerYears": 2,
    "practiceDay": "SATURDAY",
    "recruitmentStatus": "OPEN"
  },
  "candidates": [
    {
      "profileId": 11,
      "userId": 101,
      "nickname": "김드럼",
      "region": "서울",
      "careerYears": 4,
      "genres": ["ROCK", "POP"],
      "availableDays": ["SATURDAY", "SUNDAY"],
      "introduction": "라이브 공연 중심으로 활동했고 클릭 연습에 익숙합니다.",
      "relatedPosts": [
        {
          "postId": 31,
          "category": "DRUMMER_PR",
          "title": "라이브 세션 드러머입니다",
          "content": "홍대 클럽 공연과 인이어 환경 경험이 많습니다."
        }
      ]
    }
  ],
  "options": {
    "limit": 5,
    "useRag": true,
    "useLlm": true
  }
}
```

응답 예시:

```json
{
  "requestId": "recruit-1-20260619-001",
  "results": [
    {
      "profileId": 11,
      "userId": 101,
      "nickname": "김드럼",
      "finalScore": 89,
      "ruleScore": 100,
      "aiScore": 72,
      "confidence": "HIGH",
      "summary": "지역, 장르, 요일, 경력 조건이 모두 맞고 라이브/클릭 경험도 모집글과 잘 맞습니다.",
      "reasons": [
        "서울 지역으로 모집 지역과 일치합니다.",
        "ROCK/POP 장르 경험이 있습니다.",
        "토요일 합주가 가능합니다.",
        "자기소개와 PR 글에서 라이브 공연 및 클릭 연습 경험을 확인할 수 있습니다."
      ],
      "risks": [],
      "missingInformation": [
        "최근 연주 영상 URL이 있으면 더 확실히 판단할 수 있습니다."
      ],
      "retrievedEvidence": [
        {
          "sourceType": "PROFILE",
          "sourceId": "profile-11",
          "text": "라이브 공연 중심으로 활동했고 클릭 연습에 익숙합니다."
        }
      ],
      "fallbackUsed": false
    }
  ],
  "fallbackUsed": false,
  "warnings": []
}
```

## 7. Pydantic Schema 설계

초기 schema 개념:

```text
RecruitMatchRequest
  requestId: str
  recruitPost: RecruitPostInput
  candidates: list[CandidateProfileInput]
  options: MatchOptions

RecruitPostInput
  postId: int
  title: str
  content: str
  bandName: str
  genre: str
  region: str
  requiredCareerYears: int
  practiceDay: str
  recruitmentStatus: str

CandidateProfileInput
  profileId: int
  userId: int
  nickname: str
  region: str
  careerYears: int
  genres: list[str]
  availableDays: list[str]
  introduction: str | None
  relatedPosts: list[RelatedPostInput]

MatchResult
  profileId: int
  userId: int
  nickname: str
  finalScore: int
  ruleScore: int
  aiScore: int | None
  confidence: HIGH | MEDIUM | LOW
  summary: str
  reasons: list[str]
  risks: list[str]
  missingInformation: list[str]
  retrievedEvidence: list[Evidence]
  fallbackUsed: bool
```

점수는 반드시 0부터 100 사이의 정수로 제한합니다.

## 8. LangGraph Workflow 설계

현재 graph node:

```text
route_recruitment_status
  -> handle_closed_recruitment 또는 calculate_rule_scores
  -> retrieve_evidence
  -> score_with_llm
  -> build_response
```

실패 처리:

```text
score_with_llm 실패
  -> 기존 fallback result 유지
  -> build_response

validate_llm_output 실패
  -> LLM scoring 실패 warning 추가
  -> 기존 fallback result 유지
```

Mermaid 개념도:

```mermaid
flowchart TD
    A["Route recruitment status"] --> B["Handle closed recruitment"]
    A --> C["Calculate rule scores"]
    B --> F["Build response"]
    C --> D["Retrieve evidence"]
    D --> E["Score with LLM"]
    E --> F
    E --> G["Keep fallback results on failure"]
    G --> F
```

## 9. RAG 설계

초기 RAG는 후보별 작은 문서 집합에서 검색하는 방식으로 시작합니다.
현재 구현은 `app/rag.py`의 in-memory keyword retrieval입니다.

문서 생성 대상:

* 후보 프로필 introduction
* 후보의 DRUMMER_PR 게시글
* 후보의 PERFORMANCE 게시글 일부
* 모집글 title/content

문서 metadata:

```json
{
  "sourceType": "PROFILE",
  "sourceId": "profile-11",
  "profileId": 11,
  "userId": 101
}
```

chunking 초기 기준:

```text
짧은 프로필/게시글은 통째로 하나의 chunk
긴 게시글은 500~800자 단위 chunk
overlap은 초기에는 100자 이하
```

retrieval query:

```text
모집글 제목 + 모집글 내용 + 장르 + 원하는 성향 + 활동 목표
```

검색 결과는 후보별 상위 2개 evidence로 제한합니다.

현재 구현 상태:

* `RetrievalDocument`로 후보 프로필/관련 게시글을 문서화합니다.
* `InMemoryKeywordRetriever`가 모집글 기반 query와 후보 문서의 token overlap을 계산합니다.
* `retrieved_evidence`를 `/matches/recruit` 응답과 LLM prompt에 포함합니다.
* 별도 vector DB는 아직 사용하지 않습니다.

vector DB 선택은 다음 단계에서 다시 판단합니다.

* Chroma: 로컬 RAG 실험과 빠른 PoC에 유리합니다.
* PostgreSQL pgvector: 이미 PostgreSQL을 사용 중인 DrumLink 운영 구조와 데이터 일관성 측면에서 유리합니다.
* MVP 운영 전까지는 `Retriever` 추상화를 유지하고 저장소 구현만 교체할 수 있게 둡니다.

처음부터 embedding 품질에 너무 많은 시간을 쓰지 않고, LangGraph와 LLM JSON 응답 안정화부터 검증합니다.

## 10. LLM Prompt 설계

LLM은 자유 문장을 반환하지 않고 JSON만 반환해야 합니다.

System prompt 방향:

```text
You are DrumLink's drummer matching evaluator.
Return only valid JSON.
Do not invent facts.
Use only the provided recruit post, profile, and evidence.
Scores must be integers between 0 and 100.
If evidence is insufficient, lower confidence and add missingInformation.
```

User prompt 입력:

* 모집글
* 후보 프로필
* rule score
* retrieved evidence
* 출력 JSON schema 설명

금지:

* 제공되지 않은 공연 경험을 꾸며내기
* 점수만 높게 주고 이유를 빈약하게 작성하기
* JSON 외 텍스트 반환하기
* 개인정보나 민감한 추측 생성하기

## 11. Fallback Score 설계

Python 서비스에도 fallback score를 둡니다.
나중에는 같은 규칙을 Spring Boot `drumlink-domain`에도 구현합니다.

초기 규칙:

```text
region match: +30
genre match: +30
available day match: +20
career condition satisfied: +20
```

예시:

```python
rule_score = 0
if recruit.region == candidate.region:
    rule_score += 30
if recruit.genre in candidate.genres:
    rule_score += 30
if recruit.practice_day in candidate.available_days:
    rule_score += 20
if candidate.career_years >= recruit.required_career_years:
    rule_score += 20
```

Fallback result는 다음을 포함합니다.

```json
{
  "finalScore": 80,
  "ruleScore": 80,
  "aiScore": null,
  "confidence": "MEDIUM",
  "fallbackUsed": true,
  "reasons": [
    "지역 조건이 일치합니다.",
    "장르 조건이 일치합니다."
  ],
  "risks": [
    "AI 분석을 사용할 수 없어 텍스트 기반 성향 평가는 제외되었습니다."
  ]
}
```

## 12. Spring Boot 연동 계획

Spring Boot 쪽 예상 흐름:

```text
GET /api/recruits/{recruitPostId}/matches
  -> recruit post 조회
  -> public drummer profiles prefilter
  -> related posts 조회
  -> matching-ai-service POST /matches/recruit 호출
  -> 성공하면 AI 결과 반환
  -> 실패하면 domain fallback result 반환
```

Spring Boot가 Python 서비스에 넘기는 후보 수는 초기에 20명 이하로 제한합니다.

이유:

* 외부 API 호출 시간이 길어질 수 있습니다.
* context가 너무 길어지면 품질이 떨어질 수 있습니다.
* MVP에서는 상위 후보 5명 반환이면 충분합니다.

환경 변수 후보:

```properties
AI_MATCHING_SERVICE_BASE_URL=http://localhost:8090
AI_MATCHING_SERVICE_TIMEOUT_SECONDS=30
AI_MATCHING_ENABLED=true
```

## 13. 에러 처리

AI 서비스 내부 에러 유형:

| 에러 | 처리 |
| --- | --- |
| 입력 JSON 오류 | 400 |
| 후보 없음 | 200, 빈 results |
| Gemini API key 없음 | fallback result |
| Gemini API 연결 실패 | fallback result |
| Gemini API rate limit | fallback result |
| LLM timeout | fallback result |
| LLM JSON 파싱 실패 | repair 1회 후 fallback |
| LangGraph node 실패 | fallback result |
| 예상 못한 서버 오류 | 500 |

Spring Boot 연동 시에는 Python 서비스 500이 발생해도 사용자에게 바로 장애를 노출하지 않고,
백엔드 fallback matching으로 응답하는 것을 목표로 합니다.

## 14. 테스트 계획

### 14.1 Unit Test

대상:

* rule score 계산
* Pydantic schema validation
* confidence mapping
* fallback response 생성
* prompt builder

### 14.2 Graph Test

대상:

* LangGraph가 정상 순서로 실행되는지
* LLM node 실패 시 fallback으로 이동하는지
* JSON validation 실패 시 repair 또는 fallback 되는지

### 14.3 API Test

대상:

* `GET /health`
* `POST /matches/recruit`
* 후보가 없을 때
* LLM disabled 옵션일 때
* fallback response 형태

### 14.4 Manual Test

```bash
python -m pytest
uvicorn app.main:app --reload --port 8090
curl http://localhost:8090/health
curl -X POST http://localhost:8090/matches/recruit \
  -H "Content-Type: application/json" \
  -d @samples/recruit_match_request.json
```

## 15. 개발 단계

### Step 1: 프로젝트 골격

* `pyproject.toml`
* `app/main.py`
* `app/schemas.py`
* `/health`
* pytest 기본 설정

완료 기준:

```bash
uvicorn app.main:app --reload --port 8090
pytest
```

### Step 2: Fallback scoring

* `app/scoring.py`
* rule score 계산
* fallback reasons 생성
* unit test

### Step 3: 샘플 매칭 API

* `/matches/recruit`
* LLM 없이 fallback 결과 반환
* 샘플 JSON 추가

### Step 4: LLM provider 추상화와 Gemini API 연동

* `app/llm/base.py`
* `app/llm/factory.py`
* `app/llm/gemini.py`
* `app/llm/ollama.py`
* `MATCHING_AI_GEMINI_API_KEY`
* `MATCHING_AI_GEMINI_MODEL=gemini-3.5-flash`
* `MATCHING_AI_OLLAMA_BASE_URL`
* `MATCHING_AI_OLLAMA_MODEL`
* timeout 설정
* mock 가능한 provider 공통 client 구조
* API key가 없으면 LLM 호출을 건너뛰고 fallback result 반환
* Gemini structured output을 사용할 수 있으면 Pydantic schema 기반 JSON 응답을 우선 검토
* 추후 로컬 LLM 전환 시 workflow 코드는 바꾸지 않고 provider env와 구현체만 교체

### Step 5: LLM JSON scoring

* prompt 작성
* 후보별 AI score 생성
* JSON validation
* 실패 시 fallback
* 현재 구현 상태: `app/ai_scoring.py`에서 prompt 생성, LLM JSON schema 검증, fallback score와 AI score 병합을 수행합니다.
* `final_score`는 우선 `rule_score 60% + ai_score 40%`로 계산합니다.
* LLM provider 미설정, 호출 실패, JSON schema 검증 실패 시 `/matches/recruit`는 fallback 결과를 반환합니다.

### Step 6: RAG 추가

* candidate documents 생성
* keyword retrieval 또는 Chroma retrieval
* retrieved evidence를 LLM prompt에 포함
* 현재 구현 상태: `app/rag.py`에서 in-memory keyword retrieval을 수행합니다.
* Chroma/pgvector 선택 기준은 `documents/rag-vector-db-strategy-ko.md`에 기록합니다.

### Step 7: LangGraph 도입

* graph state 정의
* node 분리
* 실패 edge 처리
* graph test
* 현재 구현 상태: `app/graph/` 패키지로 state, nodes, workflow를 분리했습니다.
* `/matches/recruit`는 `run_recruit_matching_workflow`만 호출합니다.
* graph 테스트는 `tests/test_graph_workflow.py`에서 확인합니다.

### Step 8: Spring Boot 연동 준비

* API contract 고정
* timeout/fallback 정책 정리
* request/response sample 고정
* backend client 구현으로 이동
* 현재 구현 상태: `documents/matching-ai-service-api-contract-ko.md`에 계약을 정리했습니다.
* Spring Boot `drumlink-api`에 `MatchingAiClient`, `MatchingService`, `MatchingController`를 추가했습니다.
* Backend endpoint는 `GET /api/recruits/{recruitPostId}/matches`입니다.
* 추천 목록 API는 로그인한 사용자만 호출할 수 있습니다.
* 한 EC2 배포 전제에서는 Spring Boot가 `http://localhost:8090`으로 Python AI service를 호출합니다.
* Python AI service 장애/timeout/비활성화 시 Spring Boot backend fallback matching을 반환합니다.

## 16. 로깅과 관측성

초기 로그에 포함할 정보:

* requestId
* candidate count
* useRag
* useLlm
* model
* elapsed time
* fallbackUsed
* warning count

로그에 넣지 말아야 할 것:

* 전체 raw prompt
* 긴 개인정보성 텍스트
* 토큰/secret
* 사용자 연락처 원문

## 17. 보안과 개인정보 주의

AI service는 내부 서비스로 시작합니다.
외부 공개 API로 노출하지 않습니다.

주의:

* 연락 방법, SNS URL, 자기소개에는 개인정보가 들어갈 수 있습니다.
* prompt 로그를 그대로 남기지 않습니다.
* LLM이 제공되지 않은 사실을 지어내지 않도록 prompt와 validation을 설계합니다.
* 추천 결과는 "가능성이 높다"는 보조 판단이지, 확정 판단이 아닙니다.

## 18. 운영 전 고려 사항

초기 EC2 `t4g.small` 2GB 환경에서는 로컬 LLM 실행 대신 Gemini API 호출 또는 fallback matching을 사용합니다.

운영 선택지:

1. MVP 운영에서는 Spring Boot fallback matching만 사용
2. 포트폴리오 데모에서는 Gemini API 기반 AI service 사용
3. 운영 확장 시 Gemini API, 별도 LLM 서버, 또는 다른 LLM provider를 선택 가능하게 유지

따라서 `matching-ai-service`는 처음부터 교체 가능한 sidecar로 설계합니다.

## 19. 완료 기준

`matching-ai-service` 첫 구현 완료 기준:

* `/health` 동작
* `/matches/recruit` 동작
* 샘플 request로 후보 결과 반환
* rule score 계산 테스트 통과
* LLM 호출 실패 시 fallback 결과 반환
* LLM 호출 성공 시 JSON score/reason 반환
* LangGraph workflow 테스트 통과
* Spring Boot 연동용 request/response 계약 확정
