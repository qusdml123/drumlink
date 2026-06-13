package com.drumlink.api.profile;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drumlink.api.global.security.CurrentUserPrincipal;
import com.drumlink.api.profile.dto.ProfileResponse;
import com.drumlink.api.profile.dto.ProfileUpsertRequest;
import com.drumlink.common.response.ApiResponse;
import com.drumlink.domain.profile.Genre;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;

@RestController
@Validated
@RequestMapping("/api/profiles")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @PostMapping("/me")
    public ApiResponse<ProfileResponse> createMyProfile(
            @AuthenticationPrincipal CurrentUserPrincipal principal,
            @Valid @RequestBody ProfileUpsertRequest request
    ) {
        return ApiResponse.success(profileService.createMyProfile(principal.id(), request));
    }

    @PutMapping("/me")
    public ApiResponse<ProfileResponse> updateMyProfile(
            @AuthenticationPrincipal CurrentUserPrincipal principal,
            @Valid @RequestBody ProfileUpsertRequest request
    ) {
        return ApiResponse.success(profileService.updateMyProfile(principal.id(), request));
    }

    @GetMapping("/me")
    public ApiResponse<ProfileResponse> getMyProfile(@AuthenticationPrincipal CurrentUserPrincipal principal) {
        return ApiResponse.success(profileService.getMyProfile(principal.id()));
    }

    @GetMapping("/{profileId}")
    public ApiResponse<ProfileResponse> getProfile(
            @PathVariable Long profileId,
            @AuthenticationPrincipal CurrentUserPrincipal principal
    ) {
        Long currentUserId = principal == null ? null : principal.id();
        return ApiResponse.success(profileService.getProfile(
                profileId,
                currentUserId,
                principal == null ? null : principal.role()
        ));
    }

    @GetMapping("/search")
    public ApiResponse<List<ProfileResponse>> searchProfiles(
            @RequestParam(required = false) String region,
            @RequestParam(required = false) Genre genre,
            @RequestParam(required = false) @Min(0) Integer minCareerYears
    ) {
        return ApiResponse.success(profileService.searchProfiles(region, genre, minCareerYears));
    }
}
