package com.drumlink.api.matching.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MatchingAiRelatedPostRequest(
        @JsonProperty("post_id")
        Long postId,

        String category,

        String title,

        String content
) {
}
