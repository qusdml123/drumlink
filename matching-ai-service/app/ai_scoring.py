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
    if getattr(llm_client, "provider", "") == "ollama":
        return await _score_matches_with_ollama(
            request=request,
            fallback_results=fallback_results,
            llm_client=llm_client,
            evidence_by_profile_id=evidence_by_profile_id,
        )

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


async def _score_matches_with_ollama(
    request: RecruitMatchRequest,
    fallback_results: List[MatchResult],
    llm_client: LlmClient,
    evidence_by_profile_id: Optional[Mapping[int, List[Evidence]]] = None,
) -> Tuple[List[MatchResult], List[str]]:
    evidence_by_profile_id = evidence_by_profile_id or {}
    candidate_by_profile_id = {
        candidate.profile_id: candidate for candidate in request.candidates
    }
    merged_results: List[MatchResult] = []
    warnings: List[str] = []

    for fallback in fallback_results:
        candidate = candidate_by_profile_id.get(fallback.profile_id)
        if candidate is None:
            merged_results.append(fallback)
            continue

        single_request = request.model_copy(update={"candidates": [candidate]})
        single_evidence = {
            candidate.profile_id: evidence_by_profile_id.get(candidate.profile_id, [])
        }
        prompt = build_matching_prompt(single_request, [fallback], single_evidence)

        try:
            raw_response = await llm_client.generate_structured(
                prompt=prompt,
                response_schema=LlmMatchResponsePayload.model_json_schema(),
            )
        except Exception as exc:
            merged_results.append(fallback)
            warnings.append(
                f"profile_id={fallback.profile_id} LLM scoring 실패로 fallback scoring을 유지했습니다: {exc}"
            )
            continue

        llm_match = _extract_llm_match(raw_response, fallback.profile_id)
        if llm_match is None:
            merged_results.append(fallback)
            warnings.append(
                f"profile_id={fallback.profile_id} LLM 응답이 없어 fallback scoring을 유지했습니다."
            )
            continue

        merged_results.append(merge_llm_result(fallback, llm_match))

    return merged_results, warnings


def _extract_llm_match(
    raw_response: Mapping[str, object],
    profile_id: int,
) -> Optional[LlmMatchItem]:
    if "profile_id" in raw_response:
        try:
            item = LlmMatchItem.model_validate(raw_response)
        except ValidationError:
            item = None
        if item is not None and item.profile_id == profile_id:
            return item

    raw_matches = raw_response.get("matches")
    if not isinstance(raw_matches, list):
        return None

    for raw_match in raw_matches:
        if not isinstance(raw_match, Mapping):
            continue

        try:
            item = LlmMatchItem.model_validate(raw_match)
        except ValidationError:
            continue

        if item.profile_id == profile_id:
            return item

    return None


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

    expected_profile_ids = [candidate.profile_id for candidate in request.candidates]
    output_shape = {
        "matches": [
            {
                "profile_id": "candidate profile_id",
                "ai_score": "integer from 0 to 100",
                "confidence": "HIGH, MEDIUM, or LOW",
                "summary": "Korean one-sentence assessment",
                "reasons": ["Korean positive evidence from the input"],
                "risks": ["Korean mismatch or uncertainty from the input"],
                "missing_information": ["Korean useful missing information"],
            }
        ]
    }
    input_payload = {
        "recruit_post": request.recruit_post.model_dump(),
        "expected_profile_ids": expected_profile_ids,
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
    return "\n".join(
        [
            "You are scoring drummer candidates for a band recruitment post.",
            "Return only valid JSON. Do not include markdown fences or prose outside JSON.",
            "Return exactly one matches item for every profile_id in expected_profile_ids.",
            "Even when a candidate is a weak fit, include that candidate with a low ai_score.",
            "Never omit candidates. Do not invent facts that are not present in the input.",
            "For each match item, use only that candidate's own fields, fallback text, and retrieved evidence.",
            "Use Korean for summary, reasons, risks, and missing_information.",
            "OUTPUT JSON SHAPE:",
            json.dumps(output_shape, ensure_ascii=False),
            "INPUT JSON:",
            json.dumps(input_payload, ensure_ascii=False),
        ]
    )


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
            "reasons": _merge_rule_verified_text(
                fallback.reasons,
                llm_match.reasons,
                fallback,
            ),
            "risks": _merge_rule_verified_text(
                fallback.risks,
                llm_match.risks,
                fallback,
            ),
            "missing_information": _merge_rule_verified_text(
                fallback.missing_information,
                llm_match.missing_information,
                fallback,
            ),
            "fallback_used": False,
        }
    )


def _combine_scores(rule_score: int, ai_score: int) -> int:
    return round((rule_score * RULE_SCORE_WEIGHT) + (ai_score * LLM_SCORE_WEIGHT))


def _merge_rule_verified_text(
    fallback_values: List[str],
    llm_values: List[str],
    fallback: MatchResult,
) -> List[str]:
    merged = [value for value in fallback_values if value and value.strip()]
    seen = {value.strip() for value in merged}

    for value in llm_values:
        cleaned = value.strip() if value else ""
        if not cleaned or cleaned in seen:
            continue
        if _contradicts_rule_result(cleaned, fallback):
            continue

        merged.append(cleaned)
        seen.add(cleaned)

    return merged


def _contradicts_rule_result(text: str, fallback: MatchResult) -> bool:
    if "일치" not in text and "충족" not in text:
        return False

    if any("모집 지역은" in risk for risk in fallback.risks) and "지역" in text:
        return True
    if any("장르가" in risk for risk in fallback.risks) and "장르" in text:
        return True
    if any("합주 가능 여부" in risk for risk in fallback.risks) and (
        "합주" in text or "요일" in text
    ):
        return True
    if any("필요 경력" in risk and "보다 낮습니다" in risk for risk in fallback.risks) and (
        "경력" in text
    ):
        return True

    return False
