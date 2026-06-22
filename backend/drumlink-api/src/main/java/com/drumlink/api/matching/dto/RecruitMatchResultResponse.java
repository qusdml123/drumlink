package com.drumlink.api.matching.dto;

import java.util.List;

public record RecruitMatchResultResponse(
        Long profileId,
        Long userId,
        String nickname,
        int finalScore,
        int ruleScore,
        Integer aiScore,
        String confidence,
        String summary,
        List<String> reasons,
        List<String> risks,
        List<String> missingInformation,
        List<RecruitMatchEvidenceResponse> retrievedEvidence,
        boolean fallbackUsed
) {
}
