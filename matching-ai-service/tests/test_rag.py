from app.rag import (
    InMemoryKeywordRetriever,
    attach_retrieved_evidence,
    build_candidate_documents,
    build_retrieval_query,
)
from app.schemas import CandidateProfileInput, RecruitMatchRequest, RecruitPostInput, RelatedPostInput
from app.scoring import build_fallback_match_result


def test_build_candidate_documents_creates_profile_and_related_post_documents():
    documents = build_candidate_documents(
        [
            candidate(
                profile_id=1,
                related_posts=[
                    RelatedPostInput(
                        post_id=31,
                        category="DRUMMER_PR",
                        title="홍대 라이브 세션",
                        content="록 공연 경험이 많습니다.",
                    )
                ],
            )
        ]
    )

    assert len(documents) == 2
    assert documents[0].source_type == "PROFILE"
    assert documents[0].source_id == "1"
    assert "서울" in documents[0].text
    assert documents[1].source_type == "DRUMMER_PR"
    assert documents[1].source_id == "31"
    assert "록 공연 경험" in documents[1].text


def test_keyword_retriever_returns_candidate_evidence_by_recruit_context():
    request = recruit_request(
        candidates=[
            candidate(profile_id=1, region="서울", genres=["ROCK"], available_days=["SATURDAY"]),
            candidate(
                profile_id=2,
                region="부산",
                genres=["JAZZ"],
                available_days=["MONDAY"],
                introduction="재즈 레슨과 스튜디오 녹음 중심으로 활동합니다.",
            ),
        ]
    )

    evidence_by_profile_id = InMemoryKeywordRetriever().retrieve(request)

    assert 1 in evidence_by_profile_id
    assert evidence_by_profile_id[1][0].source_type == "PROFILE"
    assert "서울" in evidence_by_profile_id[1][0].text
    assert 2 not in evidence_by_profile_id


def test_attach_retrieved_evidence_to_match_results():
    request = recruit_request(candidates=[candidate(profile_id=1)])
    result = build_fallback_match_result(request.recruit_post, request.candidates[0])
    evidence_by_profile_id = InMemoryKeywordRetriever().retrieve(request)

    results = attach_retrieved_evidence([result], evidence_by_profile_id)

    assert results[0].retrieved_evidence
    assert results[0].retrieved_evidence[0].source_type == "PROFILE"


def test_build_retrieval_query_contains_recruit_signals():
    request = recruit_request(candidates=[])

    query = build_retrieval_query(request)

    assert "서울 ROCK 밴드 드러머 모집" in query
    assert "SATURDAY" in query
    assert "필요 경력 2년" in query


def recruit_request(candidates):
    return RecruitMatchRequest(
        request_id="rag-test",
        recruit_post=RecruitPostInput(
            post_id=1,
            title="서울 ROCK 밴드 드러머 모집",
            content="토요일 합주 가능한 라이브 드러머를 찾습니다.",
            band_name="Sunday Drive",
            genre="ROCK",
            region="서울",
            required_career_years=2,
            practice_day="SATURDAY",
            recruitment_status="OPEN",
        ),
        candidates=candidates,
    )


def candidate(
    profile_id,
    region="서울",
    genres=None,
    available_days=None,
    related_posts=None,
    introduction="라이브 공연 경험이 있습니다.",
):
    return CandidateProfileInput(
        profile_id=profile_id,
        user_id=100 + profile_id,
        nickname=f"후보{profile_id}",
        region=region,
        career_years=3,
        genres=genres or ["ROCK"],
        available_days=available_days or ["SATURDAY"],
        introduction=introduction,
        related_posts=related_posts or [],
    )
