package com.drumlink.api.matching.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MatchingAiRecruitMatchRequest(
        @JsonProperty("request_id")
        String requestId,

        @JsonProperty("recruit_post")
        MatchingAiRecruitPostRequest recruitPost,

        List<MatchingAiCandidateRequest> candidates,

        MatchingAiOptionsRequest options
) {
}
