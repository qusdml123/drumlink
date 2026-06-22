from app.ai_scoring import score_matches_with_llm
from app.graph.state import RecruitMatchGraphState
from app.rag import attach_retrieved_evidence
from app.schemas import RecruitMatchResponse
from app.scoring import build_fallback_match_result, sort_match_results

CLOSED_RECRUITMENT_WARNING = "모집 상태가 OPEN이 아니므로 fallback 기준의 빈 결과를 반환합니다."
LLM_DISABLED_WARNING = "use_llm=false 요청으로 fallback scoring만 사용했습니다."
LLM_NOT_CONFIGURED_WARNING = "LLM provider가 설정되지 않아 fallback scoring만 사용했습니다."
RAG_DISABLED_WARNING = "use_rag=false 요청으로 retrieval은 실행하지 않았습니다."


def route_recruitment_status(state: RecruitMatchGraphState) -> str:
    if state["request"].recruit_post.recruitment_status != "OPEN":
        return "closed"
    return "open"


def handle_closed_recruitment(state: RecruitMatchGraphState) -> RecruitMatchGraphState:
    return {
        "warnings": [*state.get("warnings", []), CLOSED_RECRUITMENT_WARNING],
        "results": [],
        "fallback_used_override": True,
    }


def calculate_rule_scores(state: RecruitMatchGraphState) -> RecruitMatchGraphState:
    request = state["request"]
    fallback_results = [
        build_fallback_match_result(request.recruit_post, candidate)
        for candidate in request.candidates
    ]
    return {
        "fallback_results": fallback_results,
        "results": fallback_results,
    }


def retrieve_evidence(state: RecruitMatchGraphState) -> RecruitMatchGraphState:
    request = state["request"]
    warnings = state.get("warnings", [])

    if not request.options.use_rag:
        return {
            "warnings": [*warnings, RAG_DISABLED_WARNING],
            "evidence_by_profile_id": {},
        }

    evidence_by_profile_id = state["retriever"].retrieve(request)
    fallback_results = attach_retrieved_evidence(
        state["fallback_results"],
        evidence_by_profile_id,
    )
    return {
        "evidence_by_profile_id": evidence_by_profile_id,
        "fallback_results": fallback_results,
        "results": fallback_results,
    }


async def score_with_llm(state: RecruitMatchGraphState) -> RecruitMatchGraphState:
    request = state["request"]
    warnings = state.get("warnings", [])

    if not request.options.use_llm:
        return {"warnings": [*warnings, LLM_DISABLED_WARNING]}

    llm_client = state["llm_client"]
    if not llm_client.status().configured:
        return {"warnings": [*warnings, LLM_NOT_CONFIGURED_WARNING]}

    try:
        results, llm_warnings = await score_matches_with_llm(
            request=request,
            fallback_results=state["fallback_results"],
            llm_client=llm_client,
            evidence_by_profile_id=state.get("evidence_by_profile_id", {}),
        )
        return {
            "results": results,
            "warnings": [*warnings, *llm_warnings],
        }
    except Exception as exc:
        return {
            "warnings": [
                *warnings,
                f"LLM scoring 실패로 fallback scoring을 사용했습니다: {exc}",
            ]
        }


def build_response(state: RecruitMatchGraphState) -> RecruitMatchGraphState:
    request = state["request"]
    sorted_results = sort_match_results(state.get("results", []), request.options.limit)
    fallback_used = state.get("fallback_used_override")
    if fallback_used is None:
        fallback_used = any(result.fallback_used for result in sorted_results)

    return {
        "response": RecruitMatchResponse(
            request_id=request.request_id,
            results=sorted_results,
            fallback_used=fallback_used,
            warnings=state.get("warnings", []),
        )
    }
