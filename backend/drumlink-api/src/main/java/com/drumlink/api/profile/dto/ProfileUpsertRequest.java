package com.drumlink.api.profile.dto;

import java.util.Set;

import com.drumlink.domain.profile.AvailableDay;
import com.drumlink.domain.profile.Genre;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public record ProfileUpsertRequest(
        @NotBlank
        @Size(max = 100)
        String region,

        @Min(0)
        @Max(80)
        int careerYears,

        @NotEmpty
        Set<Genre> genres,

        @Size(max = 2000)
        String introduction,

        @Size(max = 500)
        String youtubeUrl,

        @Size(max = 500)
        String instagramUrl,

        @NotEmpty
        Set<AvailableDay> availableDays,

        boolean isPublic
) {
}
