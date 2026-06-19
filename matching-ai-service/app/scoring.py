from typing import List

from app.schemas import CandidateProfileInput, Confidence, MatchResult, RecruitPostInput

REGION_MATCH_SCORE = 30
GENRE_MATCH_SCORE = 30
AVAILABLE_DAY_MATCH_SCORE = 20
CAREER_MATCH_SCORE = 20


def build_fallback_match_result(
    recruit_post: RecruitPostInput,
    candidate: CandidateProfileInput,
) -> MatchResult:
    score = 0
    reasons: List[str] = []
    risks: List[str] = []
    missing_information: List[str] = []

    if _normalize(recruit_post.region) == _normalize(candidate.region):
        score += REGION_MATCH_SCORE
        reasons.append(f"지역이 {candidate.region}로 모집 지역과 일치합니다.")
    else:
        risks.append(f"모집 지역은 {recruit_post.region}이고 후보 지역은 {candidate.region}입니다.")

    if _contains_normalized(candidate.genres, recruit_post.genre):
        score += GENRE_MATCH_SCORE
        reasons.append(f"{recruit_post.genre} 장르 조건이 후보 프로필 장르와 일치합니다.")
    else:
        risks.append(f"{recruit_post.genre} 장르가 후보 프로필 장르에 명확히 포함되어 있지 않습니다.")

    if _contains_normalized(candidate.available_days, recruit_post.practice_day):
        score += AVAILABLE_DAY_MATCH_SCORE
        reasons.append(f"{recruit_post.practice_day} 합주 가능 요일이 일치합니다.")
    else:
        risks.append(f"{recruit_post.practice_day} 합주 가능 여부가 후보 프로필과 일치하지 않습니다.")

    if candidate.career_years >= recruit_post.required_career_years:
        score += CAREER_MATCH_SCORE
        reasons.append(
            f"후보 경력 {candidate.career_years}년이 필요 경력 "
            f"{recruit_post.required_career_years}년을 충족합니다."
        )
    else:
        risks.append(
            f"후보 경력 {candidate.career_years}년이 필요 경력 "
            f"{recruit_post.required_career_years}년보다 낮습니다."
        )

    if not _has_text(candidate.introduction):
        missing_information.append("후보 프로필 자기소개가 비어 있어 성향 판단이 제한됩니다.")

    if not candidate.related_posts:
        missing_information.append("후보의 PR/공연 게시글 정보가 없어 활동 맥락 판단이 제한됩니다.")

    if not reasons:
        reasons.append("정형 조건에서 뚜렷한 일치 항목을 찾지 못했습니다.")

    return MatchResult(
        profile_id=candidate.profile_id,
        user_id=candidate.user_id,
        nickname=candidate.nickname,
        final_score=score,
        rule_score=score,
        ai_score=None,
        confidence=_confidence_for(score, missing_information),
        summary=_summary_for(score, candidate.nickname),
        reasons=reasons,
        risks=risks,
        missing_information=missing_information,
        retrieved_evidence=[],
        fallback_used=True,
    )


def sort_match_results(results: List[MatchResult], limit: int) -> List[MatchResult]:
    return sorted(
        results,
        key=lambda result: (result.final_score, result.rule_score, -result.profile_id),
        reverse=True,
    )[:limit]


def _confidence_for(score: int, missing_information: List[str]) -> Confidence:
    if score >= 80 and not missing_information:
        return Confidence.high
    if score >= 50:
        return Confidence.medium
    return Confidence.low


def _summary_for(score: int, nickname: str) -> str:
    if score >= 80:
        return f"{nickname}님은 모집 조건과 전반적으로 잘 맞는 후보입니다."
    if score >= 50:
        return f"{nickname}님은 일부 조건이 맞지만 추가 확인이 필요한 후보입니다."
    return f"{nickname}님은 현재 정형 조건 기준으로는 적합도가 낮은 후보입니다."


def _contains_normalized(values: List[str], expected: str) -> bool:
    normalized_expected = _normalize(expected)
    return any(_normalize(value) == normalized_expected for value in values)


def _normalize(value: str) -> str:
    return value.strip().upper()


def _has_text(value: str) -> bool:
    return value is not None and value.strip() != ""
