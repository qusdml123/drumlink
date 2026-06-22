import asyncio

from app.graph import run_recruit_matching_workflow
from app.llm import LlmProviderStatus
from app.rag import InMemoryKeywordRetriever
from app.schemas import CandidateProfileInput, RecruitMatchRequest, RecruitPostInput


def test_graph_returns_closed_recruitment_fallback_response():
    response = asyncio.run(
        run_recruit_matching_workflow(
            request=recruit_request(recruitment_status="CLOSED"),
            llm_client=UnconfiguredLlmClient(),
            retriever=InMemoryKeywordRetriever(),
        )
    )

    assert response.results == []
    assert response.fallback_used is True
    assert "모집 상태가 OPEN이 아니므로 fallback 기준의 빈 결과를 반환합니다." in response.warnings


def test_graph_uses_fallback_when_llm_is_not_configured():
    response = asyncio.run(
        run_recruit_matching_workflow(
            request=recruit_request(),
            llm_client=UnconfiguredLlmClient(),
            retriever=InMemoryKeywordRetriever(),
        )
    )

    assert response.fallback_used is True
    assert response.results[0].profile_id == 1
    assert response.results[0].rule_score == 100
    assert response.results[0].retrieved_evidence
    assert "LLM provider가 설정되지 않아 fallback scoring만 사용했습니다." in response.warnings


def test_graph_applies_llm_scores_when_provider_is_configured():
    response = asyncio.run(
        run_recruit_matching_workflow(
            request=recruit_request(),
            llm_client=ConfiguredLlmClient(),
            retriever=InMemoryKeywordRetriever(),
        )
    )

    assert response.fallback_used is False
    assert response.warnings == []
    assert response.results[0].profile_id == 1
    assert response.results[0].ai_score == 80
    assert response.results[0].final_score == 92


class UnconfiguredLlmClient:
    def status(self):
        return LlmProviderStatus(
            provider="fake",
            model="fake-model",
            configured=False,
        )

    async def generate_structured(self, prompt, response_schema):
        raise AssertionError("LLM should not be called when it is not configured.")


class ConfiguredLlmClient:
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
                    "ai_score": 80,
                    "confidence": "HIGH",
                    "summary": "AI 평가 결과입니다.",
                    "reasons": ["근거가 충분합니다."],
                    "risks": [],
                    "missing_information": [],
                }
            ]
        }


def recruit_request(recruitment_status="OPEN"):
    return RecruitMatchRequest(
        request_id="graph-test",
        recruit_post=RecruitPostInput(
            post_id=1,
            title="서울 ROCK 밴드 드러머 모집",
            content="토요일 합주 가능한 라이브 드러머를 찾습니다.",
            band_name="Sunday Drive",
            genre="ROCK",
            region="서울",
            required_career_years=2,
            practice_day="SATURDAY",
            recruitment_status=recruitment_status,
        ),
        candidates=[
            CandidateProfileInput(
                profile_id=1,
                user_id=101,
                nickname="테스트후보",
                region="서울",
                career_years=4,
                genres=["ROCK"],
                available_days=["SATURDAY"],
                introduction="라이브 공연 경험이 있습니다.",
                related_posts=[],
            )
        ],
    )
