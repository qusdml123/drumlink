from fastapi.testclient import TestClient

from app.llm import LlmProviderStatus
from app.main import app


def test_match_recruit_returns_sorted_fallback_results(monkeypatch):
    class FakeLlmClient:
        def status(self):
            return LlmProviderStatus(
                provider="gemini",
                model="gemini-3.5-flash",
                configured=False,
            )

    monkeypatch.setattr("app.main.create_llm_client", lambda settings: FakeLlmClient())
    client = TestClient(app)

    response = client.post(
        "/matches/recruit",
        json={
            "request_id": "recruit-1-test",
            "recruit_post": {
                "post_id": 1,
                "title": "서울 ROCK 밴드 드러머 모집",
                "content": "토요일 합주 가능한 드러머를 찾습니다.",
                "band_name": "Sunday Drive",
                "genre": "ROCK",
                "region": "서울",
                "required_career_years": 2,
                "practice_day": "SATURDAY",
                "recruitment_status": "OPEN",
            },
            "candidates": [
                {
                    "profile_id": 1,
                    "user_id": 101,
                    "nickname": "낮은후보",
                    "region": "부산",
                    "career_years": 1,
                    "genres": ["JAZZ"],
                    "available_days": ["SUNDAY"],
                    "introduction": "",
                    "related_posts": [],
                },
                {
                    "profile_id": 2,
                    "user_id": 102,
                    "nickname": "높은후보",
                    "region": "서울",
                    "career_years": 4,
                    "genres": ["ROCK", "POP"],
                    "available_days": ["SATURDAY"],
                    "introduction": "라이브 공연 경험이 있습니다.",
                    "related_posts": [
                        {
                            "post_id": 31,
                            "category": "DRUMMER_PR",
                            "title": "라이브 드러머입니다",
                            "content": "홍대 공연 경험이 많습니다.",
                        }
                    ],
                },
            ],
            "options": {
                "limit": 1,
                "use_rag": True,
                "use_llm": True,
            },
        },
    )

    assert response.status_code == 200
    body = response.json()
    assert body["request_id"] == "recruit-1-test"
    assert body["fallback_used"] is True
    assert len(body["results"]) == 1
    assert body["results"][0]["profile_id"] == 2
    assert body["results"][0]["final_score"] == 100
    assert body["results"][0]["fallback_used"] is True
    assert "LLM provider가 설정되지 않아 fallback scoring만 사용했습니다." in body["warnings"]


def test_match_recruit_applies_llm_scores_when_provider_is_configured(monkeypatch):
    client = TestClient(app)

    class FakeLlmClient:
        def status(self):
            return LlmProviderStatus(
                provider="fake",
                model="fake-model",
                configured=True,
            )

        async def generate_structured(self, prompt, response_schema):
            return {
                "matches": [
                    {
                        "profile_id": 1,
                        "ai_score": 95,
                        "confidence": "HIGH",
                        "summary": "낮은후보님은 소개글 기준으로 공연 성향이 잘 맞습니다.",
                        "reasons": ["자기소개에서 라이브 경험을 강조했습니다."],
                        "risks": [],
                        "missing_information": [],
                    },
                    {
                        "profile_id": 2,
                        "ai_score": 20,
                        "confidence": "LOW",
                        "summary": "높은후보님은 정형 조건은 좋지만 입력 맥락상 우선순위가 낮습니다.",
                        "reasons": ["정형 조건은 충족합니다."],
                        "risks": ["LLM 평가 기준에서 성향 일치 근거가 약합니다."],
                        "missing_information": [],
                    },
                ]
            }

    monkeypatch.setattr("app.main.create_llm_client", lambda settings: FakeLlmClient())

    response = client.post(
        "/matches/recruit",
        json={
            "request_id": "recruit-llm-test",
            "recruit_post": {
                "post_id": 1,
                "title": "서울 ROCK 밴드 드러머 모집",
                "content": "라이브 무대 경험이 많은 드러머를 찾습니다.",
                "band_name": "Sunday Drive",
                "genre": "ROCK",
                "region": "서울",
                "required_career_years": 2,
                "practice_day": "SATURDAY",
                "recruitment_status": "OPEN",
            },
            "candidates": [
                {
                    "profile_id": 1,
                    "user_id": 101,
                    "nickname": "낮은후보",
                    "region": "부산",
                    "career_years": 1,
                    "genres": ["JAZZ"],
                    "available_days": ["SUNDAY"],
                    "introduction": "록 페스티벌 라이브 세션 경험이 많습니다.",
                    "related_posts": [],
                },
                {
                    "profile_id": 2,
                    "user_id": 102,
                    "nickname": "높은후보",
                    "region": "서울",
                    "career_years": 4,
                    "genres": ["ROCK", "POP"],
                    "available_days": ["SATURDAY"],
                    "introduction": "라이브 공연 경험이 있습니다.",
                    "related_posts": [],
                },
            ],
            "options": {
                "limit": 2,
                "use_rag": True,
                "use_llm": True,
            },
        },
    )

    assert response.status_code == 200
    body = response.json()
    assert body["fallback_used"] is False
    assert body["warnings"] == []
    assert [result["profile_id"] for result in body["results"]] == [2, 1]
    assert body["results"][0]["ai_score"] == 20
    assert body["results"][0]["final_score"] == 68
    assert body["results"][0]["fallback_used"] is False
    assert body["results"][1]["ai_score"] == 95
    assert body["results"][1]["final_score"] == 38


def test_match_recruit_falls_back_when_llm_provider_fails(monkeypatch):
    client = TestClient(app)

    class FailingLlmClient:
        def status(self):
            return LlmProviderStatus(
                provider="fake",
                model="fake-model",
                configured=True,
            )

        async def generate_structured(self, prompt, response_schema):
            raise OSError("network unavailable")

    monkeypatch.setattr("app.main.create_llm_client", lambda settings: FailingLlmClient())

    response = client.post(
        "/matches/recruit",
        json={
            "request_id": "recruit-llm-failure-test",
            "recruit_post": {
                "post_id": 1,
                "title": "서울 ROCK 밴드 드러머 모집",
                "content": "토요일 합주 가능한 드러머를 찾습니다.",
                "band_name": "Sunday Drive",
                "genre": "ROCK",
                "region": "서울",
                "required_career_years": 2,
                "practice_day": "SATURDAY",
                "recruitment_status": "OPEN",
            },
            "candidates": [
                {
                    "profile_id": 2,
                    "user_id": 102,
                    "nickname": "높은후보",
                    "region": "서울",
                    "career_years": 4,
                    "genres": ["ROCK"],
                    "available_days": ["SATURDAY"],
                    "introduction": "라이브 공연 경험이 있습니다.",
                    "related_posts": [],
                }
            ],
            "options": {
                "limit": 5,
                "use_rag": True,
                "use_llm": True,
            },
        },
    )

    assert response.status_code == 200
    body = response.json()
    assert body["fallback_used"] is True
    assert body["results"][0]["profile_id"] == 2
    assert body["results"][0]["ai_score"] is None
    assert body["results"][0]["final_score"] == 100
    assert body["warnings"] == [
        "LLM scoring 실패로 fallback scoring을 사용했습니다: network unavailable"
    ]


def test_match_recruit_returns_empty_results_for_closed_recruitment():
    client = TestClient(app)

    response = client.post(
        "/matches/recruit",
        json={
            "request_id": "recruit-closed-test",
            "recruit_post": {
                "post_id": 1,
                "title": "마감된 모집글",
                "content": "마감되었습니다.",
                "band_name": "Sunday Drive",
                "genre": "ROCK",
                "region": "서울",
                "required_career_years": 2,
                "practice_day": "SATURDAY",
                "recruitment_status": "CLOSED",
            },
            "candidates": [
                {
                    "profile_id": 2,
                    "user_id": 102,
                    "nickname": "높은후보",
                    "region": "서울",
                    "career_years": 4,
                    "genres": ["ROCK"],
                    "available_days": ["SATURDAY"],
                    "introduction": "라이브 공연 경험이 있습니다.",
                    "related_posts": [],
                }
            ],
            "options": {
                "limit": 5,
                "use_rag": True,
                "use_llm": True,
            },
        },
    )

    assert response.status_code == 200
    body = response.json()
    assert body["results"] == []
    assert body["fallback_used"] is True
    assert "모집 상태가 OPEN이 아니므로 fallback 기준의 빈 결과를 반환합니다." in body["warnings"]
