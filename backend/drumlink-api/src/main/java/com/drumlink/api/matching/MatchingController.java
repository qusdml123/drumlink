package com.drumlink.api.matching;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drumlink.api.matching.dto.RecruitMatchResponse;
import com.drumlink.common.response.ApiResponse;

@RestController
@RequestMapping("/api/recruits")
public class MatchingController {

    private final MatchingService matchingService;

    public MatchingController(MatchingService matchingService) {
        this.matchingService = matchingService;
    }

    @GetMapping("/{recruitPostId}/matches")
    public ApiResponse<RecruitMatchResponse> matchRecruitment(@PathVariable Long recruitPostId) {
        return ApiResponse.success(matchingService.matchRecruitment(recruitPostId));
    }
}
