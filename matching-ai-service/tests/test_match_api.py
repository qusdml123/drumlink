from fastapi.testclient import TestClient

from app.main import app


def test_match_recruit_returns_sorted_fallback_results():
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
    assert "LLM scoring은 아직 구현되지 않아 fallback scoring을 사용했습니다." in body["warnings"]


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
