package com.drumlink.api.matching.dto;

public record RecruitMatchEvidenceResponse(
        String sourceType,
        String sourceId,
        String text
) {
}
