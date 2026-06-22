package com.drumlink.api.matching.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MatchingAiEvidenceResponse(
        @JsonProperty("source_type")
        String sourceType,

        @JsonProperty("source_id")
        String sourceId,

        String text
) {
}
