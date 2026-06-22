# DrumLink AI 매칭 서비스 기획서

최종 작성일: 2026-06-19

이 문서는 `matching-ai-service`의 제품 기획을 설명합니다.
`matching-ai-service`는 DrumLink의 모집글과 드러머 프로필을 바탕으로
드러머 추천 결과를 생성하는 로컬 AI 매칭 sidecar 서비스입니다.

## 1. 배경

DrumLink의 핵심 차별점은 단순 게시판 CRUD가 아니라, 밴드와 드러머를 더 잘 연결하는 매칭 기능입니다.

초기 계획은 다음과 같은 rule-based matching이었습니다.

```text
지역 일치: +30
장르 일치: +30
가능 요일 일치: +20
경력 조건 충족: +20
```

이 방식은 설명 가능하고 안정적이지만, 다음과 같은 비정형 조건을 이해하기 어렵습니다.

* "라이브 경험이 있는 드러머"
* "클릭 연습에 익숙한 사람"
* "자작곡 녹음에 관심 있는 사람"
* "과한 테크닉보다 곡 분위기를 살리는 스타일"
* "취미 밴드인지, 공연 지향 밴드인지"
* "오래 함께할 수 있는 성향"

따라서 DrumLink는 정형 조건은 백엔드에서 안전하게 필터링하고,
비정형 텍스트 해석은 LLM/RAG/LangGraph를 활용하는 하이브리드 매칭 방향으로 전환합니다.

## 2. 목표

`matching-ai-service`의 목표는 다음입니다.

* 모집글에 맞는 드러머 후보를 점수화합니다.
* 점수뿐 아니라 사용자가 납득할 수 있는 추천 이유를 제공합니다.
* 프로필이나 모집글에 부족한 정보가 있으면 이를 알려줍니다.
* LLM 응답을 JSON schema로 검증해 백엔드가 안전하게 사용할 수 있게 합니다.
* LLM 실패 시에도 백엔드 fallback 매칭으로 서비스가 중단되지 않게 합니다.
* 로컬 개발 환경에서 Gemini API + LangGraph + RAG 조합을 검증합니다.
* Gemini API key는 환경 변수로만 관리하고 문서나 Git에 저장하지 않습니다.

## 3. 사용자 관점의 핵심 흐름

초기 MVP에서는 밴드/팀 사용자가 모집글을 작성한 뒤 추천 드러머를 확인하는 흐름에 집중합니다.

```text
밴드 사용자
  -> 모집글 작성
  -> 추천 드러머 보기 클릭
  -> 추천 결과 확인
  -> 후보 프로필 확인
  -> 연락
```

사용자가 직접 AI에게 프롬프트를 입력하는 방식은 MVP에서 사용하지 않습니다.

좋은 UX:

```text
[추천 드러머 보기]
```

피하고 싶은 UX:

```text
프롬프트를 직접 입력해서 "나에게 맞는 드러머 찾아줘"라고 요청
```

사용자는 기존 게시글/프로필 폼을 자연스럽게 작성하고,
AI 매칭은 버튼 클릭 뒤 내부적으로 실행되는 기능이어야 합니다.

## 4. MVP 사용자 유형

### 4.1 밴드/팀 사용자

목표:

* 모집글을 작성합니다.
* 조건에 맞는 드러머 후보를 빠르게 확인합니다.
* 후보가 왜 추천되었는지 이해합니다.
* 부족하거나 위험한 조건을 확인합니다.

필요 화면:

* 모집글 작성 화면
* 모집글 상세 화면
* 추천 드러머 결과 화면

### 4.2 드러머 사용자

초기 MVP에서는 직접적인 AI 요청 주체는 아닙니다.
하지만 드러머 프로필과 PR 게시글은 매칭 재료로 사용됩니다.

향후 확장:

```text
드러머 사용자
  -> 내 프로필 작성
  -> 나에게 맞는 모집글 보기 클릭
  -> 추천 모집글 확인
```

이 기능은 MVP 이후 확장 후보입니다.

## 5. 사용자가 입력하는 정보

### 5.1 모집글 필수 정보

현재 DrumLink 모집글에는 다음 필드가 있습니다.

* 밴드명
* 장르
* 지역
* 필요 경력
* 합주 요일
* 연락 방법
* 모집 상태
* 제목
* 내용

### 5.2 AI 매칭 품질을 높이는 추가 정보

추후 모집글 입력 폼에 다음 필드를 추가하면 AI 매칭 품질이 좋아집니다.

* 밴드 소개
* 활동 목표
* 원하는 드러머 성향
* 공연 계획
* 녹음 계획
* 선호 연주 스타일
* 피하고 싶은 조건
* 합주 장소 상세
* 장비/연습 환경

예시 모집글:

```text
밴드명: Sunday Drive
지역: 서울 홍대
장르: POP, ROCK
필요 경력: 2년 이상
합주 요일: 토요일
활동 목표: 월 1회 공연과 자작곡 녹음
원하는 드러머:
라이브 경험이 있고, 클릭 연습에 익숙한 분이면 좋겠습니다.
너무 과한 테크닉보다 곡의 분위기를 잘 살리는 연주를 선호합니다.
```

## 6. AI 매칭 결과

추천 결과는 단순 점수만 보여주지 않습니다.

각 후보마다 다음 정보를 제공합니다.

* 최종 점수
* rule score
* AI score
* 추천 요약
* 추천 이유
* 리스크
* 부족한 정보
* 신뢰도
* fallback 여부

예시:

```json
{
  "profileId": 12,
  "finalScore": 87,
  "ruleScore": 80,
  "aiScore": 92,
  "confidence": "HIGH",
  "summary": "서울 기반 POP/ROCK 밴드 모집글과 지역, 장르, 토요일 합주 조건이 잘 맞습니다.",
  "reasons": [
    "지역이 서울로 일치합니다.",
    "프로필 장르에 ROCK과 POP이 포함되어 있습니다.",
    "토요일 합주 가능 요일이 일치합니다.",
    "자기소개에서 라이브 공연 경험과 클릭 연습을 언급했습니다."
  ],
  "risks": [
    "자작곡 녹음 경험은 프로필에 명확히 적혀 있지 않습니다."
  ],
  "missingInformation": [
    "최근 공연 영상 링크가 있으면 판단 정확도가 더 높아집니다."
  ],
  "fallbackUsed": false
}
```

## 7. 점수 설계

최종 점수는 rule score와 AI score를 함께 사용합니다.

초기 추천:

```text
finalScore = ruleScore * 0.6 + aiScore * 0.4
```

이유:

* 정형 조건은 DB와 rule score가 더 안정적입니다.
* LLM은 텍스트 뉘앙스와 설명 생성에 강합니다.
* LLM 점수만 사용하면 예측 가능성과 재현성이 낮아질 수 있습니다.

### 7.1 Rule Score

초기 fallback score:

```text
지역 일치: +30
장르 일치: +30
가능 요일 일치: +20
경력 조건 충족: +20
```

총점은 100점입니다.

### 7.2 AI Score

AI score는 다음 비정형 요소를 반영합니다.

* 모집글의 원하는 성향과 프로필 소개가 맞는지
* 공연 지향/취미 지향/녹음 지향이 맞는지
* 장르는 약간 달라도 실제 설명상 유사성이 있는지
* 자기소개가 충분히 신뢰 가능한지
* 프로필 내용이 너무 빈약하지 않은지
* 리스크가 큰 후보인지

AI score도 0부터 100 사이의 정수로 제한합니다.

## 8. RAG의 역할

RAG는 LLM에게 판단 근거를 모아주는 단계입니다.

전체 흐름:

```text
모집글
  -> 백엔드 정형 필터링
  -> 후보 프로필 목록
  -> RAG가 후보별 관련 텍스트 검색
  -> LLM이 근거를 보고 점수/이유 생성
```

RAG 검색 대상:

* 드러머 프로필 introduction
* 드러머 PR 게시글 content
* 모집글 title/content
* 공연 홍보글 content
* 추후 영상 설명, 포트폴리오 메타데이터

초기에는 댓글은 RAG 대상에서 제외합니다.

이유:

* 댓글은 노이즈가 많을 수 있습니다.
* 초기 매칭 품질에는 프로필과 PR 게시글이 더 중요합니다.
* 댓글까지 포함하면 개인정보/평판성 데이터 처리 기준이 복잡해질 수 있습니다.

초기 구현은 별도 vector DB 없이 in-memory keyword retrieval로 시작합니다.
Chroma와 PostgreSQL pgvector 선택 기준은 루트 `documents/rag-vector-db-strategy-ko.md`에 별도 기록합니다.

## 9. LangGraph의 역할

LangGraph는 AI 매칭 과정을 단계별 workflow로 관리합니다.

초기 graph:

```text
Input validation
  -> Candidate context preparation
  -> Retrieval
  -> Rule scoring
  -> LLM scoring
  -> JSON validation
  -> Repair or fallback
  -> Sort results
```

LangGraph를 쓰는 이유:

* 매칭 과정을 node 단위로 나눌 수 있습니다.
* 실패 지점별 fallback 처리가 쉽습니다.
* RAG 검색, LLM 호출, JSON 검증을 명확히 분리할 수 있습니다.
* 나중에 평가/로깅/재시도 정책을 추가하기 쉽습니다.

## 10. MVP 범위

초기 `matching-ai-service` MVP에 포함할 기능:

* FastAPI 서버
* `/health` API
* `/matches/recruit` API
* Pydantic request/response schema
* 샘플 모집글/후보 프로필 기반 테스트
* provider 추상화를 통한 Gemini API 호출
* LangGraph workflow
* 간단한 RAG retrieval
* rule score 계산
* LLM score와 이유 생성
* JSON schema 검증
* 실패 시 fallback 결과 생성

초기 MVP에서 제외할 기능:

* Python 서비스가 직접 PostgreSQL에 접속
* 로컬 LLM 직접 실행
* 사용자 자유 프롬프트 입력
* 자동 연락 메시지 발송
* 장기 메모리
* 댓글 기반 평판 분석
* 복잡한 vector search cluster
* Elasticsearch
* 대규모 batch indexing

## 11. Spring Boot와의 관계

Spring Boot는 계속 메인 백엔드입니다.

권장 책임 분리:

```text
Spring Boot
  -> 사용자 인증/인가
  -> DB 조회
  -> 모집글과 후보 프로필 prefilter
  -> matching-ai-service 호출
  -> 실패 시 fallback 반환

matching-ai-service
  -> 전달받은 JSON 검증
  -> RAG context 검색
  -> LangGraph workflow 실행
  -> provider 공통 client를 통한 Gemini API 호출
  -> 점수/이유/리스크 JSON 반환
```

Python 서비스가 직접 DB를 조회하는 방식은 초기 MVP에서는 피합니다.

이유:

* DB 접근 책임이 Spring Boot와 Python 서비스로 나뉘면 복잡해집니다.
* 인증/인가 처리가 분산됩니다.
* MVP에서는 Spring Boot가 후보를 JSON으로 넘기는 방식이 더 단순합니다.

## 12. 사용자 화면 아이디어

### 12.1 모집글 상세

모집글 상세 화면에 버튼 추가:

```text
[추천 드러머 보기]
```

버튼 클릭 시:

```text
추천 후보를 분석 중입니다.
```

### 12.2 추천 결과 화면

상위 후보 5명을 표시합니다.

각 후보 카드:

```text
김드럼
최종 점수 87점
신뢰도 HIGH

좋은 이유
- 지역과 합주 요일이 일치합니다.
- POP/ROCK 장르 경험이 있습니다.
- 라이브 공연 경험과 클릭 연습 경험이 모집글 요구와 맞습니다.

주의할 점
- 자작곡 녹음 경험은 명확히 적혀 있지 않습니다.

[프로필 보기]
```

### 12.3 부족한 정보 안내

프로필 정보가 부족한 후보:

```text
이 후보는 장르와 지역은 잘 맞지만 자기소개가 짧아 AI 판단 신뢰도가 낮습니다.
```

모집글 정보가 부족한 경우:

```text
더 정확한 추천을 위해 원하는 드러머 성향, 활동 목표, 합주 장소를 추가해보세요.
```

## 13. 성공 기준

초기 PoC 성공 기준:

* 로컬에서 FastAPI 서버가 실행됩니다.
* Gemini API 호출이 성공합니다.
* LLM provider 추상화 덕분에 추후 로컬 LLM 전환 범위가 `app/llm/`로 제한됩니다.
* 샘플 모집글과 후보 3명 이상에 대해 매칭 결과 JSON을 반환합니다.
* 응답에는 score, reasons, risks가 포함됩니다.
* LLM 응답이 잘못되어도 fallback 결과를 반환합니다.
* pytest가 통과합니다.
* Spring Boot에서 호출 가능한 HTTP API 계약이 정리됩니다.

제품 관점 성공 기준:

* 사용자는 왜 이 드러머가 추천되었는지 이해할 수 있습니다.
* 단순 조건 일치 이상의 텍스트 기반 이유가 보입니다.
* 추천 결과가 완전히 틀렸을 때도 fallback으로 최소 품질을 유지합니다.
* 포트폴리오에서 LLM/RAG/LangGraph 활용 의도가 명확히 드러납니다.
