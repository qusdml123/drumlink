package com.drumlink.api.matching.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MatchingAiOptionsRequest(
        int limit,

        @JsonProperty("use_rag")
        boolean useRag,

        @JsonProperty("use_llm")
        boolean useLlm
) {
}
