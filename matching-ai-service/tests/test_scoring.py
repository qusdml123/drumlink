from typing import List, Optional

from app.schemas import CandidateProfileInput, Confidence, RecruitPostInput, RelatedPostInput
from app.scoring import build_fallback_match_result, sort_match_results


def test_fallback_score_returns_100_for_full_match():
    recruit_post = recruit(
        region="서울",
        genre="ROCK",
        required_career_years=2,
        practice_day="SATURDAY",
    )
    candidate = candidate_profile(
        region="서울",
        career_years=4,
        genres=["ROCK", "POP"],
        available_days=["SATURDAY", "SUNDAY"],
        introduction="라이브 공연 중심으로 활동했고 클릭 연습에 익숙합니다.",
        related_posts=[
            RelatedPostInput(
                post_id=31,
                category="DRUMMER_PR",
                title="라이브 세션 드러머입니다",
                content="홍대 클럽 공연과 인이어 환경 경험이 많습니다.",
            )
        ],
    )

    result = build_fallback_match_result(recruit_post, candidate)

    assert result.final_score == 100
    assert result.rule_score == 100
    assert result.ai_score is None
    assert result.confidence == Confidence.high
    assert result.fallback_used is True
    assert len(result.reasons) == 4
    assert result.risks == []
    assert result.missing_information == []


def test_fallback_score_records_risks_and_missing_information():
    recruit_post = recruit(
        region="서울",
        genre="ROCK",
        required_career_years=5,
        practice_day="SATURDAY",
    )
    candidate = candidate_profile(
        region="부산",
        career_years=2,
        genres=["JAZZ"],
        available_days=["SUNDAY"],
        introduction="",
        related_posts=[],
    )

    result = build_fallback_match_result(recruit_post, candidate)

    assert result.final_score == 0
    assert result.confidence == Confidence.low
    assert len(result.risks) == 4
    assert len(result.missing_information) == 2
    assert result.reasons == ["정형 조건에서 뚜렷한 일치 항목을 찾지 못했습니다."]


def test_sort_match_results_orders_by_score_and_applies_limit():
    recruit_post = recruit(
        region="서울",
        genre="ROCK",
        required_career_years=2,
        practice_day="SATURDAY",
    )
    low = build_fallback_match_result(
        recruit_post,
        candidate_profile(profile_id=1, region="부산", career_years=1, genres=["JAZZ"], available_days=["SUNDAY"]),
    )
    high = build_fallback_match_result(
        recruit_post,
        candidate_profile(profile_id=2, region="서울", career_years=4, genres=["ROCK"], available_days=["SATURDAY"]),
    )
    medium = build_fallback_match_result(
        recruit_post,
        candidate_profile(profile_id=3, region="서울", career_years=1, genres=["ROCK"], available_days=["SUNDAY"]),
    )

    results = sort_match_results([low, high, medium], limit=2)

    assert [result.profile_id for result in results] == [2, 3]


def recruit(
    region: str,
    genre: str,
    required_career_years: int,
    practice_day: str,
) -> RecruitPostInput:
    return RecruitPostInput(
        post_id=1,
        title="서울 POP/ROCK 밴드 드러머 모집",
        content="라이브 경험이 있고 클릭 연습에 익숙한 분을 찾습니다.",
        band_name="Sunday Drive",
        genre=genre,
        region=region,
        required_career_years=required_career_years,
        practice_day=practice_day,
        recruitment_status="OPEN",
    )


def candidate_profile(
    region: str,
    career_years: int,
    genres: List[str],
    available_days: List[str],
    profile_id: int = 11,
    introduction: str = "활동 중인 드러머입니다.",
    related_posts: Optional[List[RelatedPostInput]] = None,
) -> CandidateProfileInput:
    return CandidateProfileInput(
        profile_id=profile_id,
        user_id=101,
        nickname=f"후보{profile_id}",
        region=region,
        career_years=career_years,
        genres=genres,
        available_days=available_days,
        introduction=introduction,
        related_posts=related_posts or [],
    )
