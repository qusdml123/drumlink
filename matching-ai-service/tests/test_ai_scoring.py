import asyncio

from app.ai_scoring import (
    LlmMatchItem,
    build_matching_prompt,
    merge_llm_result,
    score_matches_with_llm,
)
from app.schemas import CandidateProfileInput, Confidence, RecruitMatchRequest, RecruitPostInput
from app.scoring import build_fallback_match_result


def test_merge_llm_result_combines_rule_and_ai_score():
    recruit_post = recruit()
    fallback = build_fallback_match_result(
        recruit_post,
        candidate(profile_id=1, region="서울", genres=["ROCK"], available_days=["SATURDAY"]),
    )
    llm_match = LlmMatchItem(
        profile_id=1,
        ai_score=50,
        confidence=Confidence.medium,
        summary="AI 평가 요약입니다.",
        reasons=["AI 추천 이유입니다."],
        risks=["AI 리스크입니다."],
        missing_information=[],
    )

    result = merge_llm_result(fallback, llm_match)

    assert result.rule_score == 100
    assert result.ai_score == 50
    assert result.final_score == 80
    assert result.confidence == Confidence.medium
    assert result.summary == "AI 평가 요약입니다."
    assert "지역이 서울로 모집 지역과 일치합니다." in result.reasons
    assert "AI 추천 이유입니다." in result.reasons
    assert result.risks == ["AI 리스크입니다."]
    assert result.fallback_used is False


def test_merge_llm_result_keeps_rule_based_mismatch_text_as_source_of_truth():
    recruit_post = recruit()
    fallback = build_fallback_match_result(
        recruit_post,
        candidate(profile_id=1, region="대전", genres=["ROCK"], available_days=["SATURDAY"]),
    )
    llm_match = LlmMatchItem(
        profile_id=1,
        ai_score=60,
        confidence=Confidence.medium,
        summary="AI 평가 요약입니다.",
        reasons=["지역이 대전으로 모집 지역과 일치합니다."],
        risks=[],
        missing_information=[],
    )

    result = merge_llm_result(fallback, llm_match)

    assert "모집 지역은 서울이고 후보 지역은 대전입니다." in result.risks
    assert "지역이 대전으로 모집 지역과 일치합니다." not in result.reasons
    assert result.ai_score == 60
    assert result.fallback_used is False


def test_build_matching_prompt_contains_recruit_and_candidate_context():
    request = recruit_request()
    fallback_results = [
        build_fallback_match_result(request.recruit_post, request.candidates[0])
    ]

    prompt = build_matching_prompt(request, fallback_results)

    assert "서울 ROCK 밴드 드러머 모집" in prompt
    assert "후보1" in prompt
    assert "rule_score" in prompt
    assert "expected_profile_ids" in prompt
    assert "Never omit candidates" in prompt


def test_score_matches_with_llm_keeps_fallback_for_missing_llm_result():
    request = recruit_request(
        candidates=[
            candidate(profile_id=1, region="서울", genres=["ROCK"], available_days=["SATURDAY"]),
            candidate(profile_id=2, region="부산", genres=["JAZZ"], available_days=["SUNDAY"]),
        ]
    )
    fallback_results = [
        build_fallback_match_result(request.recruit_post, item)
        for item in request.candidates
    ]

    class FakeLlmClient:
        async def generate_structured(self, prompt, response_schema):
            return {
                "matches": [
                    {
                        "profile_id": 1,
                        "ai_score": 70,
                        "confidence": "HIGH",
                        "summary": "AI 결과입니다.",
                        "reasons": ["AI 이유입니다."],
                        "risks": [],
                        "missing_information": [],
                    }
                ]
            }

    results, warnings = asyncio.run(
        score_matches_with_llm(
            request=request,
            fallback_results=fallback_results,
            llm_client=FakeLlmClient(),
        )
    )

    assert results[0].fallback_used is False
    assert results[0].ai_score == 70
    assert results[1].fallback_used is True
    assert warnings == ["LLM 응답이 없는 후보 1명은 fallback scoring을 유지했습니다."]


def test_score_matches_with_ollama_scores_each_candidate_individually():
    request = recruit_request(
        candidates=[
            candidate(profile_id=1, region="서울", genres=["ROCK"], available_days=["SATURDAY"]),
            candidate(profile_id=2, region="부산", genres=["JAZZ"], available_days=["SUNDAY"]),
        ]
    )
    fallback_results = [
        build_fallback_match_result(request.recruit_post, item)
        for item in request.candidates
    ]

    class FakeOllamaClient:
        provider = "ollama"

        def __init__(self):
            self.calls = 0

        async def generate_structured(self, prompt, response_schema):
            self.calls += 1
            profile_id = 1 if '"expected_profile_ids": [1]' in prompt else 2
            return {
                "matches": [
                    {
                        "profile_id": profile_id,
                        "ai_score": 80 if profile_id == 1 else 10,
                        "confidence": "HIGH" if profile_id == 1 else "LOW",
                        "summary": f"후보{profile_id} AI 결과입니다.",
                        "reasons": [f"후보{profile_id} AI 이유입니다."],
                        "risks": [],
                        "missing_information": [],
                    }
                ]
            }

    fake_llm = FakeOllamaClient()

    results, warnings = asyncio.run(
        score_matches_with_llm(
            request=request,
            fallback_results=fallback_results,
            llm_client=fake_llm,
        )
    )

    assert fake_llm.calls == 2
    assert [result.profile_id for result in results] == [1, 2]
    assert [result.fallback_used for result in results] == [False, False]
    assert [result.ai_score for result in results] == [80, 10]
    assert warnings == []


def test_score_matches_with_ollama_keeps_valid_match_when_response_has_malformed_extra_item():
    request = recruit_request(
        candidates=[
            candidate(profile_id=1, region="서울", genres=["ROCK"], available_days=["SATURDAY"]),
        ]
    )
    fallback_results = [
        build_fallback_match_result(request.recruit_post, item)
        for item in request.candidates
    ]

    class FakeOllamaClient:
        provider = "ollama"

        async def generate_structured(self, prompt, response_schema):
            return {
                "matches": [
                    {
                        "profile_id": 1,
                        "ai_score": 80,
                        "confidence": "HIGH",
                        "summary": "후보1 AI 결과입니다.",
                        "reasons": ["후보1 AI 이유입니다."],
                        "risks": [],
                        "missing_information": [],
                    },
                    {"matches": []},
                ]
            }

    results, warnings = asyncio.run(
        score_matches_with_llm(
            request=request,
            fallback_results=fallback_results,
            llm_client=FakeOllamaClient(),
        )
    )

    assert results[0].fallback_used is False
    assert results[0].ai_score == 80
    assert warnings == []


def recruit_request(candidates=None):
    return RecruitMatchRequest(
        request_id="test",
        recruit_post=recruit(),
        candidates=candidates
        or [
            candidate(
                profile_id=1,
                region="서울",
                genres=["ROCK"],
                available_days=["SATURDAY"],
            )
        ],
    )


def recruit():
    return RecruitPostInput(
        post_id=1,
        title="서울 ROCK 밴드 드러머 모집",
        content="라이브 경험이 있는 드러머를 찾습니다.",
        band_name="Sunday Drive",
        genre="ROCK",
        region="서울",
        required_career_years=2,
        practice_day="SATURDAY",
        recruitment_status="OPEN",
    )


def candidate(profile_id, region, genres, available_days):
    return CandidateProfileInput(
        profile_id=profile_id,
        user_id=100 + profile_id,
        nickname=f"후보{profile_id}",
        region=region,
        career_years=3,
        genres=genres,
        available_days=available_days,
        introduction="라이브 공연 경험이 있습니다.",
        related_posts=[],
    )
