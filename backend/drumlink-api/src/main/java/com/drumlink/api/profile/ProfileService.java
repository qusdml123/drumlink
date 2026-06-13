package com.drumlink.api.profile;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.drumlink.api.profile.dto.ProfileResponse;
import com.drumlink.api.profile.dto.ProfileUpsertRequest;
import com.drumlink.common.exception.BusinessException;
import com.drumlink.common.exception.ErrorCode;
import com.drumlink.domain.profile.DrummerProfile;
import com.drumlink.domain.profile.DrummerProfileRepository;
import com.drumlink.domain.profile.Genre;
import com.drumlink.domain.user.UserRole;

@Service
public class ProfileService {

    private final DrummerProfileRepository drummerProfileRepository;

    public ProfileService(DrummerProfileRepository drummerProfileRepository) {
        this.drummerProfileRepository = drummerProfileRepository;
    }

    @Transactional
    public ProfileResponse createMyProfile(Long userId, ProfileUpsertRequest request) {
        drummerProfileRepository.findByUserId(userId)
                .ifPresent(profile -> {
                    throw new BusinessException(ErrorCode.CONFLICT, "Drummer profile already exists");
                });

        DrummerProfile profile = DrummerProfile.create(
                userId,
                request.region(),
                request.careerYears(),
                request.genres(),
                request.introduction(),
                request.youtubeUrl(),
                request.instagramUrl(),
                request.availableDays(),
                request.isPublic()
        );
        return ProfileResponse.from(drummerProfileRepository.save(profile));
    }

    @Transactional
    public ProfileResponse updateMyProfile(Long userId, ProfileUpsertRequest request) {
        DrummerProfile profile = drummerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Drummer profile not found"));

        profile.update(
                request.region(),
                request.careerYears(),
                request.genres(),
                request.introduction(),
                request.youtubeUrl(),
                request.instagramUrl(),
                request.availableDays(),
                request.isPublic()
        );
        return ProfileResponse.from(profile);
    }

    @Transactional(readOnly = true)
    public ProfileResponse getMyProfile(Long userId) {
        return drummerProfileRepository.findByUserId(userId)
                .map(ProfileResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Drummer profile not found"));
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Long profileId, Long currentUserId, UserRole currentUserRole) {
        DrummerProfile profile = drummerProfileRepository.findById(profileId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Drummer profile not found"));

        if (!profile.isPublic() && !canReadPrivateProfile(profile, currentUserId, currentUserRole)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "Private drummer profile");
        }

        return ProfileResponse.from(profile);
    }

    @Transactional(readOnly = true)
    public List<ProfileResponse> searchProfiles(String region, Genre genre, Integer minCareerYears) {
        String normalizedRegion = StringUtils.hasText(region) ? region : null;
        return drummerProfileRepository.searchPublicProfiles(normalizedRegion, genre, minCareerYears)
                .stream()
                .map(ProfileResponse::from)
                .toList();
    }

    private boolean canReadPrivateProfile(DrummerProfile profile, Long currentUserId, UserRole currentUserRole) {
        if (currentUserId == null || currentUserRole == null) {
            return false;
        }

        return profile.getUserId().equals(currentUserId) || currentUserRole == UserRole.ADMIN;
    }
}
