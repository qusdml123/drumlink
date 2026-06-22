import json
from typing import Dict, List, Mapping, Optional, Tuple

from pydantic import BaseModel, Field, ValidationError

from app.llm import LlmClient
from app.schemas import Confidence, Evidence, MatchResult, RecruitMatchRequest

LLM_SCORE_WEIGHT = 0.4
RULE_SCORE_WEIGHT = 0.6


class LlmMatchItem(BaseModel):
    profile_id: int
    ai_score: int = Field(ge=0, le=100)
    confidence: Confidence
    summary: str = Field(min_length=1)
    reasons: List[str] = Field(default_factory=list)
    risks: List[str] = Field(default_factory=list)
    missing_information: List[str] = Field(default_factory=list)


class LlmMatchResponsePayload(BaseModel):
    matches: List[LlmMatchItem] = Field(default_factory=list)


class LlmScoringError(RuntimeError):
    pass


async def score_matches_with_llm(
    request: RecruitMatchRequest,
    fallback_results: List[MatchResult],
    llm_client: LlmClient,
    evidence_by_profile_id: Optional[Mapping[int, List[Evidence]]] = None,
) -> Tuple[List[MatchResult], List[str]]:
    prompt = build_matching_prompt(request, fallback_results, evidence_by_profile_id)
    raw_response = await llm_client.generate_structured(
        prompt=prompt,
        response_schema=LlmMatchResponsePayload.model_json_schema(),
    )

    try:
        payload = LlmMatchResponsePayload.model_validate(raw_response)
    except ValidationError as exc:
        raise LlmScoringError("LLM response did not match expected schema.") from exc

    llm_matches = {item.profile_id: item for item in payload.matches}
    if not llm_matches:
        raise LlmScoringError("LLM response did not contain any match results.")

    merged_results: List[MatchResult] = []
    warnings: List[str] = []

    for fallback in fallback_results:
        llm_match = llm_matches.get(fallback.profile_id)
        if llm_match is None:
            merged_results.append(fallback)
            continue

        merged_results.append(merge_llm_result(fallback, llm_match))

    missing_count = sum(1 for result in merged_results if result.fallback_used)
    if missing_count:
        warnings.append(
            f"LLM 응답이 없는 후보 {missing_count}명은 fallback scoring을 유지했습니다."
        )

    return merged_results, warnings


def build_matching_prompt(
    request: RecruitMatchRequest,
    fallback_results: List[MatchResult],
    evidence_by_profile_id: Optional[Mapping[int, List[Evidence]]] = None,
) -> str:
    evidence_by_profile_id = evidence_by_profile_id or {}
    fallback_by_profile_id: Dict[int, MatchResult] = {
        result.profile_id: result for result in fallback_results
    }
    candidates = []
    for candidate in request.candidates:
        fallback = fallback_by_profile_id.get(candidate.profile_id)
        candidates.append(
            {
                "profile_id": candidate.profile_id,
                "nickname": candidate.nickname,
                "region": candidate.region,
                "career_years": candidate.career_years,
                "genres": candidate.genres,
                "available_days": candidate.available_days,
                "introduction": candidate.introduction,
                "related_posts": [
                    {
                        "post_id": post.post_id,
                        "category": post.category,
                        "title": post.title,
                        "content": post.content,
                    }
                    for post in candidate.related_posts
                ],
                "rule_score": fallback.rule_score if fallback else None,
                "fallback_reasons": fallback.reasons if fallback else [],
                "fallback_risks": fallback.risks if fallback else [],
                "missing_information": fallback.missing_information if fallback else [],
                "retrieved_evidence": [
                    evidence.model_dump()
                    for evidence in evidence_by_profile_id.get(candidate.profile_id, [])
                ],
            }
        )

    payload = {
        "instruction": (
            "You are scoring drummer candidates for a band recruitment post. "
            "Return only JSON matching the provided schema. "
            "Do not invent facts that are not present in the input. "
            "Use Korean for summary, reasons, risks, and missing_information."
        ),
        "recruit_post": request.recruit_post.model_dump(),
        "candidates": candidates,
        "scoring_rules": {
            "ai_score": "0 to 100",
            "confidence": ["HIGH", "MEDIUM", "LOW"],
            "reasons": "Concrete positive evidence from the input.",
            "risks": "Potential mismatch or uncertainty.",
            "missing_information": "Useful information that is absent.",
            "retrieved_evidence": "Use retrieved evidence first. Do not invent facts outside input evidence.",
        },
    }
    return json.dumps(payload, ensure_ascii=False)


def merge_llm_result(
    fallback: MatchResult,
    llm_match: LlmMatchItem,
) -> MatchResult:
    final_score = _combine_scores(
        rule_score=fallback.rule_score,
        ai_score=llm_match.ai_score,
    )

    return fallback.model_copy(
        update={
            "final_score": final_score,
            "ai_score": llm_match.ai_score,
            "confidence": llm_match.confidence,
            "summary": llm_match.summary,
            "reasons": _prefer_llm_text(llm_match.reasons, fallback.reasons),
            "risks": _prefer_llm_text(llm_match.risks, fallback.risks),
            "missing_information": _prefer_llm_text(
                llm_match.missing_information,
                fallback.missing_information,
            ),
            "fallback_used": False,
        }
    )


def _combine_scores(rule_score: int, ai_score: int) -> int:
    return round((rule_score * RULE_SCORE_WEIGHT) + (ai_score * LLM_SCORE_WEIGHT))


def _prefer_llm_text(llm_values: List[str], fallback_values: List[str]) -> List[str]:
    cleaned = [value.strip() for value in llm_values if value and value.strip()]
    if cleaned:
        return cleaned
    return fallback_values
