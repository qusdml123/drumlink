package com.drumlink.api.matching.dto;

import java.util.List;

public record RecruitMatchResponse(
        String requestId,
        List<RecruitMatchResultResponse> results,
        boolean fallbackUsed,
        List<String> warnings
) {
}
