package com.drumlink.infra.persistence.profile;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.drumlink.domain.profile.DrummerProfile;
import com.drumlink.domain.profile.DrummerProfileRepository;
import com.drumlink.domain.profile.Genre;

@Repository
public class DrummerProfileRepositoryAdapter implements DrummerProfileRepository {

    private final DrummerProfileJpaRepository drummerProfileJpaRepository;

    public DrummerProfileRepositoryAdapter(DrummerProfileJpaRepository drummerProfileJpaRepository) {
        this.drummerProfileJpaRepository = drummerProfileJpaRepository;
    }

    @Override
    public DrummerProfile save(DrummerProfile profile) {
        return drummerProfileJpaRepository.save(profile);
    }

    @Override
    public Optional<DrummerProfile> findById(Long id) {
        return drummerProfileJpaRepository.findById(id);
    }

    @Override
    public Optional<DrummerProfile> findByUserId(Long userId) {
        return drummerProfileJpaRepository.findByUserId(userId);
    }

    @Override
    public List<DrummerProfile> findPublicProfiles() {
        return drummerProfileJpaRepository.findPublicProfiles();
    }

    @Override
    public List<DrummerProfile> searchPublicProfiles(String region, Genre genre, Integer minCareerYears) {
        return drummerProfileJpaRepository.searchPublicProfiles(region, genre, minCareerYears);
    }
}
