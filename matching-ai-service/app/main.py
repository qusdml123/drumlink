from fastapi import FastAPI

from app.config import get_settings
from app.graph import run_recruit_matching_workflow
from app.llm import create_llm_client
from app.rag import InMemoryKeywordRetriever
from app.schemas import HealthResponse, RecruitMatchRequest, RecruitMatchResponse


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
    settings = get_settings()
    return await run_recruit_matching_workflow(
        request=request,
        llm_client=create_llm_client(settings),
        retriever=InMemoryKeywordRetriever(),
    )
