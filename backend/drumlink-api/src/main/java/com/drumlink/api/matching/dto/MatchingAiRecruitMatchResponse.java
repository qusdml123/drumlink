package com.drumlink.api.matching.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MatchingAiRecruitMatchResponse(
        @JsonProperty("request_id")
        String requestId,

        List<MatchingAiMatchResultResponse> results,

        @JsonProperty("fallback_used")
        boolean fallbackUsed,

        List<String> warnings
) {
}
