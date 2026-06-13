package com.drumlink.infra.persistence.profile;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.drumlink.domain.profile.DrummerProfile;

public interface DrummerProfileJpaRepository extends JpaRepository<DrummerProfile, Long> {

    Optional<DrummerProfile> findByUserId(Long userId);

    @Query("select profile from DrummerProfile profile where profile.isPublic = true")
    List<DrummerProfile> findPublicProfiles();
}
