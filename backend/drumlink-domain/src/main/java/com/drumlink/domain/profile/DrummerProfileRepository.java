package com.drumlink.domain.profile;

import java.util.List;
import java.util.Optional;

public interface DrummerProfileRepository {

    DrummerProfile save(DrummerProfile profile);

    Optional<DrummerProfile> findById(Long id);

    Optional<DrummerProfile> findByUserId(Long userId);

    List<DrummerProfile> findPublicProfiles();

    List<DrummerProfile> searchPublicProfiles(String region, Genre genre, Integer minCareerYears);
}
