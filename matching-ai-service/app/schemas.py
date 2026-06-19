from enum import Enum
from typing import List, Optional

from pydantic import BaseModel, Field


class HealthResponse(BaseModel):
    status: str = Field(examples=["UP"])
    service: str
    model: str
    ollama_base_url: str
    ollama_available: bool


class Confidence(str, Enum):
    high = "HIGH"
    medium = "MEDIUM"
    low = "LOW"


class RelatedPostInput(BaseModel):
    post_id: int
    category: str
    title: str
    content: str


class RecruitPostInput(BaseModel):
    post_id: int
    title: str
    content: str
    band_name: str
    genre: str
    region: str
    required_career_years: int = Field(ge=0)
    practice_day: str
    recruitment_status: str


class CandidateProfileInput(BaseModel):
    profile_id: int
    user_id: int
    nickname: str
    region: str
    career_years: int = Field(ge=0)
    genres: List[str] = Field(default_factory=list)
    available_days: List[str] = Field(default_factory=list)
    introduction: Optional[str] = None
    related_posts: List[RelatedPostInput] = Field(default_factory=list)


class MatchOptions(BaseModel):
    limit: int = Field(default=5, ge=1, le=20)
    use_rag: bool = True
    use_llm: bool = True


class RecruitMatchRequest(BaseModel):
    request_id: str
    recruit_post: RecruitPostInput
    candidates: List[CandidateProfileInput] = Field(default_factory=list)
    options: MatchOptions = Field(default_factory=MatchOptions)


class Evidence(BaseModel):
    source_type: str
    source_id: str
    text: str


class MatchResult(BaseModel):
    profile_id: int
    user_id: int
    nickname: str
    final_score: int = Field(ge=0, le=100)
    rule_score: int = Field(ge=0, le=100)
    ai_score: Optional[int] = Field(default=None, ge=0, le=100)
    confidence: Confidence
    summary: str
    reasons: List[str] = Field(default_factory=list)
    risks: List[str] = Field(default_factory=list)
    missing_information: List[str] = Field(default_factory=list)
    retrieved_evidence: List[Evidence] = Field(default_factory=list)
    fallback_used: bool


class RecruitMatchResponse(BaseModel):
    request_id: str
    results: List[MatchResult] = Field(default_factory=list)
    fallback_used: bool
    warnings: List[str] = Field(default_factory=list)
