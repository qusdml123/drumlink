package com.drumlink.api.post;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drumlink.api.post.dto.PerformancePostRequest;
import com.drumlink.api.post.dto.PostCreateRequest;
import com.drumlink.api.post.dto.PostResponse;
import com.drumlink.api.post.dto.PostUpdateRequest;
import com.drumlink.api.post.dto.RecruitPostRequest;
import com.drumlink.common.exception.BusinessException;
import com.drumlink.common.exception.ErrorCode;
import com.drumlink.domain.performance.PerformancePost;
import com.drumlink.domain.performance.PerformancePostRepository;
import com.drumlink.domain.profile.AvailableDay;
import com.drumlink.domain.profile.Genre;
import com.drumlink.domain.post.Post;
import com.drumlink.domain.post.PostCategory;
import com.drumlink.domain.post.PostRepository;
import com.drumlink.domain.recruit.RecruitPost;
import com.drumlink.domain.recruit.RecruitPostRepository;
import com.drumlink.domain.recruit.RecruitmentStatus;
import com.drumlink.domain.user.UserRole;

class PostServiceTest {

    private InMemoryPostRepository repository;
    private InMemoryPerformancePostRepository performanceRepository;
    private InMemoryRecruitPostRepository recruitRepository;
    private PostService postService;

    @BeforeEach
    void setUp() {
        repository = new InMemoryPostRepository();
        performanceRepository = new InMemoryPerformancePostRepository();
        recruitRepository = new InMemoryRecruitPostRepository();
        postService = new PostService(repository, performanceRepository, recruitRepository);
    }

    @Test
    void createPostSavesPostWithCurrentUserId() {
        PostResponse response = postService.createPost(
                1L,
                new PostCreateRequest(PostCategory.DRUMMER_PR, "title", "content", "Seoul", null, null)
        );

        assertThat(response.userId()).isEqualTo(1L);
        assertThat(response.category()).isEqualTo(PostCategory.DRUMMER_PR);
        assertThat(response.region()).isEqualTo("Seoul");
    }

    @Test
    void searchPostsFiltersByCategoryAndRegion() {
        postService.createPost(1L, new PostCreateRequest(PostCategory.DRUMMER_PR, "a", "content", "Seoul", null, null));
        postService.createPost(2L, new PostCreateRequest(PostCategory.RECRUIT, "b", "content", "Seoul", null, recruitRequest()));
        postService.createPost(3L, new PostCreateRequest(PostCategory.DRUMMER_PR, "c", "content", "Busan", null, null));

        List<PostResponse> responses = postService.searchPosts(PostCategory.DRUMMER_PR, "Seoul");

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().title()).isEqualTo("a");
    }

    @Test
    void getPostIncreasesViewCount() {
        PostResponse created = postService.createPost(
                1L,
                new PostCreateRequest(PostCategory.PERFORMANCE, "title", "content", null, performanceRequest(), null)
        );

        PostResponse response = postService.getPost(created.id());

        assertThat(response.viewCount()).isEqualTo(1L);
    }

    @Test
    void updatePostRejectsNonOwner() {
        PostResponse created = postService.createPost(
                1L,
                new PostCreateRequest(PostCategory.RECRUIT, "title", "content", "Seoul", null, recruitRequest())
        );

        assertThatThrownBy(() -> postService.updatePost(
                created.id(),
                2L,
                UserRole.USER,
                new PostUpdateRequest("updated", "content", "Busan", null, recruitRequest())
        ))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    void updatePostAllowsAdmin() {
        PostResponse created = postService.createPost(
                1L,
                new PostCreateRequest(PostCategory.RECRUIT, "title", "content", "Seoul", null, recruitRequest())
        );

        PostResponse response = postService.updatePost(
                created.id(),
                2L,
                UserRole.ADMIN,
                new PostUpdateRequest("updated", "updated content", "Busan", null, recruitRequest("Busan", RecruitmentStatus.CLOSED))
        );

        assertThat(response.title()).isEqualTo("updated");
        assertThat(response.region()).isEqualTo("Busan");
        assertThat(response.recruit().region()).isEqualTo("Busan");
        assertThat(response.recruit().recruitmentStatus()).isEqualTo(RecruitmentStatus.CLOSED);
    }

    @Test
    void deletePostRemovesPostForOwner() {
        PostResponse created = postService.createPost(
                1L,
                new PostCreateRequest(PostCategory.RECRUIT, "title", "content", "Seoul", null, recruitRequest())
        );

        postService.deletePost(created.id(), 1L, UserRole.USER);

        assertThatThrownBy(() -> postService.getPost(created.id()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void createPerformancePostRequiresPerformanceDetail() {
        assertThatThrownBy(() -> postService.createPost(
                1L,
                new PostCreateRequest(PostCategory.PERFORMANCE, "title", "content", "Seoul", null, null)
        ))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT_VALUE);
    }

    @Test
    void createRecruitPostReturnsRecruitDetail() {
        PostResponse response = postService.createPost(
                1L,
                new PostCreateRequest(PostCategory.RECRUIT, "title", "content", "Seoul", null, recruitRequest())
        );

        assertThat(response.recruit()).isNotNull();
        assertThat(response.recruit().bandName()).isEqualTo("DrumLink Band");
        assertThat(response.recruit().recruitmentStatus()).isEqualTo(RecruitmentStatus.OPEN);
    }

    private PerformancePostRequest performanceRequest() {
        return new PerformancePostRequest(
                LocalDateTime.of(2026, 7, 1, 19, 30),
                "Rolling Hall",
                30000,
                "https://image.example/poster.png"
        );
    }

    private RecruitPostRequest recruitRequest() {
        return recruitRequest("Seoul", RecruitmentStatus.OPEN);
    }

    private RecruitPostRequest recruitRequest(String region, RecruitmentStatus recruitmentStatus) {
        return new RecruitPostRequest(
                "DrumLink Band",
                Genre.ROCK,
                region,
                2,
                AvailableDay.SATURDAY,
                "kakao: drumlink",
                recruitmentStatus
        );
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
            return new ArrayList<>(posts.values());
        }

        @Override
        public List<Post> findByCategory(PostCategory category) {
            return posts.values()
                    .stream()
                    .filter(post -> post.getCategory() == category)
                    .toList();
        }

        @Override
        public List<Post> search(PostCategory category, String region) {
            return posts.values()
                    .stream()
                    .filter(post -> category == null || post.getCategory() == category)
                    .filter(post -> region == null || region.equals(post.getRegion()))
                    .toList();
        }

        @Override
        public void delete(Post post) {
            posts.remove(post.getId());
        }

        private void setId(Post post, Long id) {
            try {
                Field idField = Post.class.getDeclaredField("id");
                idField.setAccessible(true);
                idField.set(post, id);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        }
    }

    private static class InMemoryPerformancePostRepository implements PerformancePostRepository {

        private final Map<Long, PerformancePost> performancePosts = new LinkedHashMap<>();
        private long nextId = 1L;

        @Override
        public PerformancePost save(PerformancePost performancePost) {
            if (performancePost.getId() == null) {
                setId(performancePost, nextId++);
            }
            performancePosts.put(performancePost.getPostId(), performancePost);
            return performancePost;
        }

        @Override
        public Optional<PerformancePost> findByPostId(Long postId) {
            return Optional.ofNullable(performancePosts.get(postId));
        }

        @Override
        public void deleteByPostId(Long postId) {
            performancePosts.remove(postId);
        }

        private void setId(PerformancePost performancePost, Long id) {
            try {
                Field idField = PerformancePost.class.getDeclaredField("id");
                idField.setAccessible(true);
                idField.set(performancePost, id);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        }
    }

    private static class InMemoryRecruitPostRepository implements RecruitPostRepository {

        private final Map<Long, RecruitPost> recruitPosts = new LinkedHashMap<>();
        private long nextId = 1L;

        @Override
        public RecruitPost save(RecruitPost recruitPost) {
            if (recruitPost.getId() == null) {
                setId(recruitPost, nextId++);
            }
            recruitPosts.put(recruitPost.getPostId(), recruitPost);
            return recruitPost;
        }

        @Override
        public Optional<RecruitPost> findById(Long id) {
            return recruitPosts.values()
                    .stream()
                    .filter(recruitPost -> recruitPost.getId().equals(id))
                    .findFirst();
        }

        @Override
        public Optional<RecruitPost> findByPostId(Long postId) {
            return Optional.ofNullable(recruitPosts.get(postId));
        }

        @Override
        public List<RecruitPost> findByRecruitmentStatus(RecruitmentStatus recruitmentStatus) {
            return recruitPosts.values()
                    .stream()
                    .filter(recruitPost -> recruitPost.getRecruitmentStatus() == recruitmentStatus)
                    .toList();
        }

        @Override
        public void deleteByPostId(Long postId) {
            recruitPosts.remove(postId);
        }

        private void setId(RecruitPost recruitPost, Long id) {
            try {
                Field idField = RecruitPost.class.getDeclaredField("id");
                idField.setAccessible(true);
                idField.set(recruitPost, id);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        }
    }
}
