package com.drumlink.api.post;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drumlink.api.post.dto.PostCreateRequest;
import com.drumlink.api.post.dto.PostResponse;
import com.drumlink.api.post.dto.PostUpdateRequest;
import com.drumlink.common.exception.BusinessException;
import com.drumlink.common.exception.ErrorCode;
import com.drumlink.domain.post.Post;
import com.drumlink.domain.post.PostCategory;
import com.drumlink.domain.post.PostRepository;
import com.drumlink.domain.user.UserRole;

class PostServiceTest {

    private InMemoryPostRepository repository;
    private PostService postService;

    @BeforeEach
    void setUp() {
        repository = new InMemoryPostRepository();
        postService = new PostService(repository);
    }

    @Test
    void createPostSavesPostWithCurrentUserId() {
        PostResponse response = postService.createPost(
                1L,
                new PostCreateRequest(PostCategory.DRUMMER_PR, "title", "content", "Seoul")
        );

        assertThat(response.userId()).isEqualTo(1L);
        assertThat(response.category()).isEqualTo(PostCategory.DRUMMER_PR);
        assertThat(response.region()).isEqualTo("Seoul");
    }

    @Test
    void searchPostsFiltersByCategoryAndRegion() {
        postService.createPost(1L, new PostCreateRequest(PostCategory.DRUMMER_PR, "a", "content", "Seoul"));
        postService.createPost(2L, new PostCreateRequest(PostCategory.RECRUIT, "b", "content", "Seoul"));
        postService.createPost(3L, new PostCreateRequest(PostCategory.DRUMMER_PR, "c", "content", "Busan"));

        List<PostResponse> responses = postService.searchPosts(PostCategory.DRUMMER_PR, "Seoul");

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().title()).isEqualTo("a");
    }

    @Test
    void getPostIncreasesViewCount() {
        PostResponse created = postService.createPost(
                1L,
                new PostCreateRequest(PostCategory.PERFORMANCE, "title", "content", null)
        );

        PostResponse response = postService.getPost(created.id());

        assertThat(response.viewCount()).isEqualTo(1L);
    }

    @Test
    void updatePostRejectsNonOwner() {
        PostResponse created = postService.createPost(
                1L,
                new PostCreateRequest(PostCategory.RECRUIT, "title", "content", "Seoul")
        );

        assertThatThrownBy(() -> postService.updatePost(
                created.id(),
                2L,
                UserRole.USER,
                new PostUpdateRequest("updated", "content", "Busan")
        ))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    void updatePostAllowsAdmin() {
        PostResponse created = postService.createPost(
                1L,
                new PostCreateRequest(PostCategory.RECRUIT, "title", "content", "Seoul")
        );

        PostResponse response = postService.updatePost(
                created.id(),
                2L,
                UserRole.ADMIN,
                new PostUpdateRequest("updated", "updated content", "Busan")
        );

        assertThat(response.title()).isEqualTo("updated");
        assertThat(response.region()).isEqualTo("Busan");
    }

    @Test
    void deletePostRemovesPostForOwner() {
        PostResponse created = postService.createPost(
                1L,
                new PostCreateRequest(PostCategory.RECRUIT, "title", "content", "Seoul")
        );

        postService.deletePost(created.id(), 1L, UserRole.USER);

        assertThatThrownBy(() -> postService.getPost(created.id()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_FOUND);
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
}
