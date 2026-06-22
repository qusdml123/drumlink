package com.drumlink.api.matching.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MatchingAiMatchResultResponse(
        @JsonProperty("profile_id")
        Long profileId,

        @JsonProperty("user_id")
        Long userId,

        String nickname,

        @JsonProperty("final_score")
        int finalScore,

        @JsonProperty("rule_score")
        int ruleScore,

        @JsonProperty("ai_score")
        Integer aiScore,

        String confidence,

        String summary,

        List<String> reasons,

        List<String> risks,

        @JsonProperty("missing_information")
        List<String> missingInformation,

        @JsonProperty("retrieved_evidence")
        List<MatchingAiEvidenceResponse> retrievedEvidence,

        @JsonProperty("fallback_used")
        boolean fallbackUsed
) {
}
