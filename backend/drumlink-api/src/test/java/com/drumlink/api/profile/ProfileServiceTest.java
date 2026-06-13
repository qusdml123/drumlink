package com.drumlink.api.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drumlink.api.profile.dto.ProfileResponse;
import com.drumlink.api.profile.dto.ProfileUpsertRequest;
import com.drumlink.common.exception.BusinessException;
import com.drumlink.common.exception.ErrorCode;
import com.drumlink.domain.profile.AvailableDay;
import com.drumlink.domain.profile.DrummerProfile;
import com.drumlink.domain.profile.DrummerProfileRepository;
import com.drumlink.domain.profile.Genre;
import com.drumlink.domain.user.UserRole;

class ProfileServiceTest {

    private InMemoryDrummerProfileRepository repository;
    private ProfileService profileService;

    @BeforeEach
    void setUp() {
        repository = new InMemoryDrummerProfileRepository();
        profileService = new ProfileService(repository);
    }

    @Test
    void createMyProfileRejectsDuplicateProfile() {
        profileService.createMyProfile(1L, request(true, "Seoul", 3, Genre.ROCK));

        assertThatThrownBy(() -> profileService.createMyProfile(1L, request(true, "Seoul", 5, Genre.JAZZ)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.CONFLICT);
    }

    @Test
    void getProfileRejectsPrivateProfileForAnonymousUser() {
        ProfileResponse created = profileService.createMyProfile(1L, request(false, "Seoul", 3, Genre.ROCK));

        assertThatThrownBy(() -> profileService.getProfile(created.id(), null, null))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    void getProfileAllowsPrivateProfileForOwner() {
        ProfileResponse created = profileService.createMyProfile(1L, request(false, "Seoul", 3, Genre.ROCK));

        ProfileResponse response = profileService.getProfile(created.id(), 1L, UserRole.USER);

        assertThat(response.id()).isEqualTo(created.id());
        assertThat(response.isPublic()).isFalse();
    }

    @Test
    void searchProfilesReturnsOnlyMatchingPublicProfiles() {
        profileService.createMyProfile(1L, request(true, "Seoul", 3, Genre.ROCK));
        profileService.createMyProfile(2L, request(true, "Busan", 8, Genre.JAZZ));
        profileService.createMyProfile(3L, request(false, "Seoul", 10, Genre.ROCK));

        List<ProfileResponse> responses = profileService.searchProfiles("Seoul", Genre.ROCK, 2);

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().userId()).isEqualTo(1L);
    }

    private ProfileUpsertRequest request(boolean isPublic, String region, int careerYears, Genre genre) {
        return new ProfileUpsertRequest(
                region,
                careerYears,
                EnumSet.of(genre),
                "session drummer",
                "https://youtube.example/drummer",
                "https://instagram.example/drummer",
                EnumSet.of(AvailableDay.SATURDAY),
                isPublic
        );
    }

    private static class InMemoryDrummerProfileRepository implements DrummerProfileRepository {

        private final Map<Long, DrummerProfile> profiles = new LinkedHashMap<>();
        private long nextId = 1L;

        @Override
        public DrummerProfile save(DrummerProfile profile) {
            if (profile.getId() == null) {
                setId(profile, nextId++);
            }
            profiles.put(profile.getId(), profile);
            return profile;
        }

        @Override
        public Optional<DrummerProfile> findById(Long id) {
            return Optional.ofNullable(profiles.get(id));
        }

        @Override
        public Optional<DrummerProfile> findByUserId(Long userId) {
            return profiles.values()
                    .stream()
                    .filter(profile -> profile.getUserId().equals(userId))
                    .findFirst();
        }

        @Override
        public List<DrummerProfile> findPublicProfiles() {
            return profiles.values()
                    .stream()
                    .filter(DrummerProfile::isPublic)
                    .toList();
        }

        @Override
        public List<DrummerProfile> searchPublicProfiles(String region, Genre genre, Integer minCareerYears) {
            return profiles.values()
                    .stream()
                    .filter(DrummerProfile::isPublic)
                    .filter(profile -> region == null || profile.getRegion().equals(region))
                    .filter(profile -> genre == null || profile.getGenres().contains(genre))
                    .filter(profile -> minCareerYears == null || profile.getCareerYears() >= minCareerYears)
                    .collect(Collectors.toCollection(ArrayList::new));
        }

        private void setId(DrummerProfile profile, Long id) {
            try {
                Field idField = DrummerProfile.class.getDeclaredField("id");
                idField.setAccessible(true);
                idField.set(profile, id);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        }
    }
}
