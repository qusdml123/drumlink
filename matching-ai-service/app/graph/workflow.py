from functools import lru_cache

from langgraph.graph import END, START, StateGraph

from app.graph.nodes import (
    build_response,
    calculate_rule_scores,
    handle_closed_recruitment,
    retrieve_evidence,
    route_recruitment_status,
    score_with_llm,
)
from app.graph.state import RecruitMatchGraphState
from app.llm import LlmClient
from app.rag import Retriever
from app.schemas import RecruitMatchRequest, RecruitMatchResponse


@lru_cache
def build_recruit_match_graph():
    graph = StateGraph(RecruitMatchGraphState)

    graph.add_node("handle_closed_recruitment", handle_closed_recruitment)
    graph.add_node("calculate_rule_scores", calculate_rule_scores)
    graph.add_node("retrieve_evidence", retrieve_evidence)
    graph.add_node("score_with_llm", score_with_llm)
    graph.add_node("build_response", build_response)

    graph.add_conditional_edges(
        START,
        route_recruitment_status,
        {
            "closed": "handle_closed_recruitment",
            "open": "calculate_rule_scores",
        },
    )
    graph.add_edge("handle_closed_recruitment", "build_response")
    graph.add_edge("calculate_rule_scores", "retrieve_evidence")
    graph.add_edge("retrieve_evidence", "score_with_llm")
    graph.add_edge("score_with_llm", "build_response")
    graph.add_edge("build_response", END)

    return graph.compile(name="recruit_match_graph")


async def run_recruit_matching_workflow(
    request: RecruitMatchRequest,
    llm_client: LlmClient,
    retriever: Retriever,
) -> RecruitMatchResponse:
    graph = build_recruit_match_graph()
    final_state = await graph.ainvoke(
        {
            "request": request,
            "llm_client": llm_client,
            "retriever": retriever,
            "warnings": [],
            "evidence_by_profile_id": {},
            "fallback_results": [],
            "results": [],
            "fallback_used_override": None,
            "response": None,
        }
    )

    response = final_state.get("response")
    if response is None:
        raise RuntimeError("Recruit match graph did not build a response.")
    return response
