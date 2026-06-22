package com.drumlink.api.matching.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MatchingAiRecruitPostRequest(
        @JsonProperty("post_id")
        Long postId,

        String title,

        String content,

        @JsonProperty("band_name")
        String bandName,

        String genre,

        String region,

        @JsonProperty("required_career_years")
        int requiredCareerYears,

        @JsonProperty("practice_day")
        String practiceDay,

        @JsonProperty("recruitment_status")
        String recruitmentStatus
) {
}
