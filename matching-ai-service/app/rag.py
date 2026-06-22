import re
from dataclasses import dataclass
from typing import Dict, List, Protocol

from app.schemas import CandidateProfileInput, Evidence, MatchResult, RecruitMatchRequest

MAX_EVIDENCE_PER_CANDIDATE = 2
STOP_TOKENS = {
    "가능한",
    "경력",
    "내용",
    "닉네임",
    "드러머",
    "모집",
    "밴드",
    "소개",
    "요일",
    "장르",
    "제목",
    "지역",
    "찾습니다",
    "카테고리",
    "게시글",
    "필요",
}


@dataclass(frozen=True)
class RetrievalDocument:
    profile_id: int
    source_type: str
    source_id: str
    text: str


class Retriever(Protocol):
    def retrieve(
        self,
        request: RecruitMatchRequest,
        max_per_candidate: int = MAX_EVIDENCE_PER_CANDIDATE,
    ) -> Dict[int, List[Evidence]]:
        ...


class InMemoryKeywordRetriever:
    def retrieve(
        self,
        request: RecruitMatchRequest,
        max_per_candidate: int = MAX_EVIDENCE_PER_CANDIDATE,
    ) -> Dict[int, List[Evidence]]:
        query_tokens = _tokenize(build_retrieval_query(request))
        documents = build_candidate_documents(request.candidates)

        scored_documents = [
            (document.profile_id, _score_document(query_tokens, document), document)
            for document in documents
        ]
        evidence_by_profile_id: Dict[int, List[Evidence]] = {}

        for profile_id, score, document in sorted(
            scored_documents,
            key=lambda item: (item[0], item[1], item[2].source_type, item[2].source_id),
            reverse=True,
        ):
            if score <= 0:
                continue

            current = evidence_by_profile_id.setdefault(profile_id, [])
            if len(current) >= max_per_candidate:
                continue

            current.append(
                Evidence(
                    source_type=document.source_type,
                    source_id=document.source_id,
                    text=document.text,
                )
            )

        return evidence_by_profile_id


def build_candidate_documents(candidates: List[CandidateProfileInput]) -> List[RetrievalDocument]:
    documents: List[RetrievalDocument] = []

    for candidate in candidates:
        profile_text = _compact_text(
            [
                f"닉네임: {candidate.nickname}",
                f"지역: {candidate.region}",
                f"경력: {candidate.career_years}년",
                f"장르: {', '.join(candidate.genres)}",
                f"가능 요일: {', '.join(candidate.available_days)}",
                f"소개: {candidate.introduction or ''}",
            ]
        )
        documents.append(
            RetrievalDocument(
                profile_id=candidate.profile_id,
                source_type="PROFILE",
                source_id=str(candidate.profile_id),
                text=profile_text,
            )
        )

        for post in candidate.related_posts:
            post_text = _compact_text(
                [
                    f"게시글 카테고리: {post.category}",
                    f"제목: {post.title}",
                    f"내용: {post.content}",
                ]
            )
            documents.append(
                RetrievalDocument(
                    profile_id=candidate.profile_id,
                    source_type=post.category,
                    source_id=str(post.post_id),
                    text=post_text,
                )
            )

    return documents


def build_retrieval_query(request: RecruitMatchRequest) -> str:
    recruit_post = request.recruit_post
    return _compact_text(
        [
            recruit_post.title,
            recruit_post.content,
            recruit_post.genre,
            recruit_post.region,
            recruit_post.practice_day,
            f"필요 경력 {recruit_post.required_career_years}년",
        ]
    )


def attach_retrieved_evidence(
    results: List[MatchResult],
    evidence_by_profile_id: Dict[int, List[Evidence]],
) -> List[MatchResult]:
    return [
        result.model_copy(
            update={
                "retrieved_evidence": evidence_by_profile_id.get(result.profile_id, []),
            }
        )
        for result in results
    ]


def _score_document(query_tokens: List[str], document: RetrievalDocument) -> int:
    document_tokens = set(_tokenize(document.text))
    return sum(1 for token in query_tokens if token in document_tokens)


def _tokenize(value: str) -> List[str]:
    tokens = re.findall(r"[0-9A-Za-z가-힣]+", value.upper())
    return [token for token in tokens if len(token) >= 2 and token not in STOP_TOKENS]


def _compact_text(values: List[str]) -> str:
    return " ".join(value.strip() for value in values if value and value.strip())
