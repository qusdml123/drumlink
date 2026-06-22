package com.drumlink.api.matching;

import java.util.Optional;

import com.drumlink.api.matching.dto.MatchingAiRecruitMatchRequest;
import com.drumlink.api.matching.dto.MatchingAiRecruitMatchResponse;

public interface MatchingAiClient {

    Optional<MatchingAiRecruitMatchResponse> matchRecruitment(MatchingAiRecruitMatchRequest request);
}
