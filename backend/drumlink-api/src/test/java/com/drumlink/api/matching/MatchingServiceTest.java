package com.drumlink.api.matching;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Field;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drumlink.api.matching.dto.MatchingAiMatchResultResponse;
import com.drumlink.api.matching.dto.MatchingAiRecruitMatchRequest;
import com.drumlink.api.matching.dto.MatchingAiRecruitMatchResponse;
import com.drumlink.api.matching.dto.RecruitMatchResponse;
import com.drumlink.common.exception.BusinessException;
import com.drumlink.common.exception.ErrorCode;
import com.drumlink.domain.post.Post;
import com.drumlink.domain.post.PostCategory;
import com.drumlink.domain.post.PostRepository;
import com.drumlink.domain.profile.AvailableDay;
import com.drumlink.domain.profile.DrummerProfile;
import com.drumlink.domain.profile.DrummerProfileRepository;
import com.drumlink.domain.profile.Genre;
import com.drumlink.domain.recruit.RecruitPost;
import com.drumlink.domain.recruit.RecruitPostRepository;
import com.drumlink.domain.recruit.RecruitmentStatus;
import com.drumlink.domain.user.OAuthProvider;
import com.drumlink.domain.user.User;
import com.drumlink.domain.user.UserRepository;

class MatchingServiceTest {

    private InMemoryPostRepository postRepository;
    private InMemoryRecruitPostRepository recruitPostRepository;
    private InMemoryDrummerProfileRepository drummerProfileRepository;
    private InMemoryUserRepository userRepository;
    private FakeMatchingAiClient matchingAiClient;
    private MatchingService matchingService;

    @BeforeEach
    void setUp() {
        postRepository = new InMemoryPostRepository();
        recruitPostRepository = new InMemoryRecruitPostRepository();
        drummerProfileRepository = new InMemoryDrummerProfileRepository();
        userRepository = new InMemoryUserRepository();
        matchingAiClient = new FakeMatchingAiClient();
        matchingService = new MatchingService(
                postRepository,
                recruitPostRepository,
                drummerProfileRepository,
                userRepository,
                matchingAiClient
        );
    }

    @Test
    void matchRecruitmentReturnsAiServiceResponseWhenAvailable() {
        Post post = saveRecruitPost();
        saveCandidate(11L, 101L, "AI후보");
        matchingAiClient.response = Optional.of(new MatchingAiRecruitMatchResponse(
                "recruit-" + post.getId(),
                List.of(new MatchingAiMatchResultResponse(
                        11L,
                        101L,
                        "AI후보",
                        98,
                        100,
                        95,
                        "HIGH",
                        "AI service result",
                        List.of("AI reason"),
                        List.of(),
                        List.of(),
                        List.of(),
                        false
                )),
                false,
                List.of()
        ));

        RecruitMatchResponse response = matchingService.matchRecruitment(post.getId());

        assertThat(response.fallbackUsed()).isFalse();
        assertThat(response.results()).hasSize(1);
        assertThat(response.results().getFirst().aiScore()).isEqualTo(95);
        assertThat(matchingAiClient.lastRequest.requestId()).isEqualTo("recruit-" + post.getId());
        assertThat(matchingAiClient.lastRequest.candidates()).hasSize(1);
    }

    @Test
    void matchRecruitmentFallsBackWhenAiServiceIsUnavailable() {
        Post post = saveRecruitPost();
        saveCandidate(11L, 101L, "Fallback후보");
        matchingAiClient.response = Optional.empty();

        RecruitMatchResponse response = matchingService.matchRecruitment(post.getId());

        assertThat(response.fallbackUsed()).isTrue();
        assertThat(response.warnings()).contains("matching-ai-service 호출 실패로 backend fallback matching을 사용했습니다.");
        assertThat(response.results()).hasSize(1);
        assertThat(response.results().getFirst().profileId()).isEqualTo(11L);
        assertThat(response.results().getFirst().finalScore()).isEqualTo(100);
        assertThat(response.results().getFirst().nickname()).isEqualTo("Fallback후보");
    }

    @Test
    void matchRecruitmentRejectsNonRecruitPost() {
        Post post = Post.create(1L, PostCategory.DRUMMER_PR, "PR", "content", "서울");
        postRepository.save(post);

        assertThatThrownBy(() -> matchingService.matchRecruitment(post.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT_VALUE);
    }

    private Post saveRecruitPost() {
        Post post = postRepository.save(Post.create(1L, PostCategory.RECRUIT, "서울 ROCK 모집", "토요일 합주", "서울"));
        recruitPostRepository.save(RecruitPost.create(
                post.getId(),
                "Sunday Drive",
                Genre.ROCK,
                "서울",
                2,
                AvailableDay.SATURDAY,
                "kakao"
        ));
        return post;
    }

    private void saveCandidate(Long profileId, Long userId, String nickname) {
        User user = User.createKakaoUser("kakao-" + userId, "user" + userId + "@example.com", nickname);
        setId(user, userId);
        userRepository.save(user);

        DrummerProfile profile = DrummerProfile.create(
                userId,
                "서울",
                4,
                EnumSet.of(Genre.ROCK),
                "라이브 공연 경험이 있습니다.",
                null,
                null,
                EnumSet.of(AvailableDay.SATURDAY),
                true
        );
        setId(profile, profileId);
        drummerProfileRepository.save(profile);
    }

    private static class FakeMatchingAiClient implements MatchingAiClient {

        private Optional<MatchingAiRecruitMatchResponse> response = Optional.empty();
        private MatchingAiRecruitMatchRequest lastRequest;

        @Override
        public Optional<MatchingAiRecruitMatchResponse> matchRecruitment(MatchingAiRecruitMatchRequest request) {
            this.lastRequest = request;
            return response;
        }
    }

    private static class InMemoryPostRepository implements PostRepository {

        private final Map<Long, Post> posts = new LinkedHashMap<>();
        private long nextId = 1L;

        @Override
        public Post save(Post post) {
            if (post.getId() == null) {
                setId(post, nextId++);
            }
            posts.put(post.getId(), post);
            return post;
        }

        @Override
        public Optional<Post> findById(Long id) {
            return Optional.ofNullable(posts.get(id));
        }

        @Override
        public List<Post> findAll() {
            return List.copyOf(posts.values());
        }

        @Override
        public List<Post> findByCategory(PostCategory category) {
            return posts.values().stream()
                    .filter(post -> post.getCategory() == category)
                    .toList();
        }

        @Override
        public List<Post> search(PostCategory category, String region) {
            return posts.values().stream()
                    .filter(post -> category == null || post.getCategory() == category)
                    .filter(post -> region == null || post.getRegion().equals(region))
                    .toList();
        }

        @Override
        public void delete(Post post) {
            posts.remove(post.getId());
        }
    }

    private static class InMemoryRecruitPostRepository implements RecruitPostRepository {

        private final Map<Long, RecruitPost> recruitPosts = new LinkedHashMap<>();

        @Override
        public RecruitPost save(RecruitPost recruitPost) {
            recruitPosts.put(recruitPost.getPostId(), recruitPost);
            return recruitPost;
        }

        @Override
        public Optional<RecruitPost> findById(Long id) {
            return recruitPosts.values().stream()
                    .filter(recruitPost -> id.equals(recruitPost.getId()))
                    .findFirst();
        }

        @Override
        public Optional<RecruitPost> findByPostId(Long postId) {
            return Optional.ofNullable(recruitPosts.get(postId));
        }

        @Override
        public List<RecruitPost> findByRecruitmentStatus(RecruitmentStatus recruitmentStatus) {
            return recruitPosts.values().stream()
                    .filter(recruitPost -> recruitPost.getRecruitmentStatus() == recruitmentStatus)
                    .toList();
        }

        @Override
        public void deleteByPostId(Long postId) {
            recruitPosts.remove(postId);
        }
    }

    private static class InMemoryDrummerProfileRepository implements DrummerProfileRepository {

        private final Map<Long, DrummerProfile> profiles = new LinkedHashMap<>();

        @Override
        public DrummerProfile save(DrummerProfile profile) {
            profiles.put(profile.getId(), profile);
            return profile;
        }

        @Override
        public Optional<DrummerProfile> findById(Long id) {
            return Optional.ofNullable(profiles.get(id));
        }

        @Override
        public Optional<DrummerProfile> findByUserId(Long userId) {
            return profiles.values().stream()
                    .filter(profile -> profile.getUserId().equals(userId))
                    .findFirst();
        }

        @Override
        public List<DrummerProfile> findPublicProfiles() {
            return profiles.values().stream()
                    .filter(DrummerProfile::isPublic)
                    .toList();
        }

        @Override
        public List<DrummerProfile> searchPublicProfiles(String region, Genre genre, Integer minCareerYears) {
            return findPublicProfiles();
        }
    }

    private static class InMemoryUserRepository implements UserRepository {

        private final Map<Long, User> users = new LinkedHashMap<>();

        @Override
        public User save(User user) {
            users.put(user.getId(), user);
            return user;
        }

        @Override
        public Optional<User> findById(Long id) {
            return Optional.ofNullable(users.get(id));
        }

        @Override
        public Optional<User> findByProviderAndProviderId(OAuthProvider provider, String providerId) {
            return users.values().stream()
                    .filter(user -> user.getProvider() == provider)
                    .filter(user -> user.getProviderId().equals(providerId))
                    .findFirst();
        }
    }

    private static void setId(Object entity, Long id) {
        try {
            Field idField = entity.getClass().getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(entity, id);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
