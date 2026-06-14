package com.drumlink.api.post.dto;

import com.drumlink.domain.profile.AvailableDay;
import com.drumlink.domain.profile.Genre;
import com.drumlink.domain.recruit.RecruitmentStatus;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RecruitPostRequest(
        @NotBlank
        @Size(max = 100)
        String bandName,

        @NotNull
        Genre genre,

        @NotBlank
        @Size(max = 100)
        String region,

        @Min(0)
        @Max(80)
        int requiredCareerYears,

        @NotNull
        AvailableDay practiceDay,

        @NotBlank
        @Size(max = 255)
        String contactMethod,

        RecruitmentStatus recruitmentStatus
) {
}
