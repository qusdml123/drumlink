from fastapi import FastAPI

from app.ai_scoring import score_matches_with_llm
from app.config import get_settings
from app.llm import create_llm_client
from app.rag import InMemoryKeywordRetriever, attach_retrieved_evidence
from app.schemas import HealthResponse, RecruitMatchRequest, RecruitMatchResponse
from app.scoring import build_fallback_match_result, sort_match_results


app = FastAPI(
    title="DrumLink Matching AI Service",
    version="0.1.0",
    description="Provider-agnostic LLM/RAG drummer matching service for DrumLink.",
)


@app.get("/health", response_model=HealthResponse)
def health() -> HealthResponse:
    settings = get_settings()
    llm_status = create_llm_client(settings).status()
    return HealthResponse(
        status="UP",
        service=settings.service_name,
        llm_provider=llm_status.provider,
        model=llm_status.model,
        llm_configured=llm_status.configured,
    )


@app.post("/matches/recruit", response_model=RecruitMatchResponse)
async def match_recruitment(request: RecruitMatchRequest) -> RecruitMatchResponse:
    warnings = []

    if request.recruit_post.recruitment_status != "OPEN":
        warnings.append("모집 상태가 OPEN이 아니므로 fallback 기준의 빈 결과를 반환합니다.")
        return RecruitMatchResponse(
            request_id=request.request_id,
            results=[],
            fallback_used=True,
            warnings=warnings,
        )

    fallback_results = [
        build_fallback_match_result(request.recruit_post, candidate)
        for candidate in request.candidates
    ]
    evidence_by_profile_id = {}

    if request.options.use_rag:
        retriever = InMemoryKeywordRetriever()
        evidence_by_profile_id = retriever.retrieve(request)
        fallback_results = attach_retrieved_evidence(fallback_results, evidence_by_profile_id)
    else:
        warnings.append("use_rag=false 요청으로 retrieval은 실행하지 않았습니다.")

    results = fallback_results

    if not request.options.use_llm:
        warnings.append("use_llm=false 요청으로 fallback scoring만 사용했습니다.")
    else:
        settings = get_settings()
        llm_client = create_llm_client(settings)
        llm_status = llm_client.status()
        if not llm_status.configured:
            warnings.append("LLM provider가 설정되지 않아 fallback scoring만 사용했습니다.")
        else:
            try:
                results, llm_warnings = await score_matches_with_llm(
                    request=request,
                    fallback_results=fallback_results,
                    llm_client=llm_client,
                    evidence_by_profile_id=evidence_by_profile_id,
                )
                warnings.extend(llm_warnings)
            except Exception as exc:
                warnings.append(f"LLM scoring 실패로 fallback scoring을 사용했습니다: {exc}")

    sorted_results = sort_match_results(results, request.options.limit)

    return RecruitMatchResponse(
        request_id=request.request_id,
        results=sorted_results,
        fallback_used=any(result.fallback_used for result in sorted_results),
        warnings=warnings,
    )
