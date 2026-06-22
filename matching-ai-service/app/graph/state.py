from typing import Dict, List, Optional, TypedDict

from app.llm import LlmClient
from app.rag import Retriever
from app.schemas import Evidence, MatchResult, RecruitMatchRequest, RecruitMatchResponse


class RecruitMatchGraphState(TypedDict, total=False):
    request: RecruitMatchRequest
    llm_client: LlmClient
    retriever: Retriever
    warnings: List[str]
    fallback_results: List[MatchResult]
    evidence_by_profile_id: Dict[int, List[Evidence]]
    results: List[MatchResult]
    fallback_used_override: Optional[bool]
    response: Optional[RecruitMatchResponse]
