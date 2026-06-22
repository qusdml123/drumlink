package com.drumlink.api.matching.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MatchingAiCandidateRequest(
        @JsonProperty("profile_id")
        Long profileId,

        @JsonProperty("user_id")
        Long userId,

        String nickname,

        String region,

        @JsonProperty("career_years")
        int careerYears,

        List<String> genres,

        @JsonProperty("available_days")
        List<String> availableDays,

        String introduction,

        @JsonProperty("related_posts")
        List<MatchingAiRelatedPostRequest> relatedPosts
) {
}
