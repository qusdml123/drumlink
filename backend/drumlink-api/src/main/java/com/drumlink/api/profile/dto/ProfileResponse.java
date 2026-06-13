package com.drumlink.api.profile.dto;

import java.time.LocalDateTime;
import java.util.Set;

import com.drumlink.domain.profile.AvailableDay;
import com.drumlink.domain.profile.DrummerProfile;
import com.drumlink.domain.profile.Genre;

public record ProfileResponse(
        Long id,
        Long userId,
        String region,
        int careerYears,
        Set<Genre> genres,
        String introduction,
        String youtubeUrl,
        String instagramUrl,
        Set<AvailableDay> availableDays,
        boolean isPublic,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static ProfileResponse from(DrummerProfile profile) {
        return new ProfileResponse(
                profile.getId(),
                profile.getUserId(),
                profile.getRegion(),
                profile.getCareerYears(),
                profile.getGenres(),
                profile.getIntroduction(),
                profile.getYoutubeUrl(),
                profile.getInstagramUrl(),
                profile.getAvailableDays(),
                profile.isPublic(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}
