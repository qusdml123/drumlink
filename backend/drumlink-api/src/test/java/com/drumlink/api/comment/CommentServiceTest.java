package com.drumlink.api.comment;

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

import com.drumlink.api.comment.dto.CommentCreateRequest;
import com.drumlink.api.comment.dto.CommentResponse;
import com.drumlink.common.exception.BusinessException;
import com.drumlink.common.exception.ErrorCode;
import com.drumlink.domain.comment.Comment;
import com.drumlink.domain.comment.CommentRepository;
import com.drumlink.domain.post.Post;
import com.drumlink.domain.post.PostCategory;
import com.drumlink.domain.post.PostRepository;
import com.drumlink.domain.user.UserRole;

class CommentServiceTest {

    private InMemoryCommentRepository commentRepository;
    private InMemoryPostRepository postRepository;
    private CommentService commentService;

    @BeforeEach
    void setUp() {
        commentRepository = new InMemoryCommentRepository();
        postRepository = new InMemoryPostRepository();
        commentService = new CommentService(commentRepository, postRepository);
    }

    @Test
    void createCommentSavesCommentForExistingPost() {
        Post post = postRepository.save(Post.create(1L, PostCategory.DRUMMER_PR, "title", "content", "Seoul"));

        CommentResponse response = commentService.createComment(
                post.getId(),
                2L,
                new CommentCreateRequest("좋은 공연 기대합니다.")
        );

        assertThat(response.postId()).isEqualTo(post.getId());
        assertThat(response.userId()).isEqualTo(2L);
        assertThat(response.content()).isEqualTo("좋은 공연 기대합니다.");
    }

    @Test
    void createCommentRejectsMissingPost() {
        assertThatThrownBy(() -> commentService.createComment(
                999L,
                1L,
                new CommentCreateRequest("comment")
        ))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void getCommentsReturnsCommentsForPostOnly() {
        Post firstPost = postRepository.save(Post.create(1L, PostCategory.DRUMMER_PR, "a", "content", "Seoul"));
        Post secondPost = postRepository.save(Post.create(1L, PostCategory.RECRUIT, "b", "content", "Busan"));
        commentService.createComment(firstPost.getId(), 2L, new CommentCreateRequest("first"));
        commentService.createComment(secondPost.getId(), 3L, new CommentCreateRequest("other"));
        commentService.createComment(firstPost.getId(), 4L, new CommentCreateRequest("second"));

        List<CommentResponse> responses = commentService.getComments(firstPost.getId());

        assertThat(responses).extracting(CommentResponse::content)
                .containsExactly("first", "second");
    }

    @Test
    void deleteCommentRejectsNonOwner() {
        Post post = postRepository.save(Post.create(1L, PostCategory.DRUMMER_PR, "title", "content", "Seoul"));
        CommentResponse comment = commentService.createComment(
                post.getId(),
                2L,
                new CommentCreateRequest("owner comment")
        );

        assertThatThrownBy(() -> commentService.deleteComment(comment.id(), 3L, UserRole.USER))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    void deleteCommentAllowsOwner() {
        Post post = postRepository.save(Post.create(1L, PostCategory.DRUMMER_PR, "title", "content", "Seoul"));
        CommentResponse comment = commentService.createComment(
                post.getId(),
                2L,
                new CommentCreateRequest("owner comment")
        );

        commentService.deleteComment(comment.id(), 2L, UserRole.USER);

        assertThat(commentRepository.findById(comment.id())).isEmpty();
    }

    @Test
    void deleteCommentAllowsAdmin() {
        Post post = postRepository.save(Post.create(1L, PostCategory.DRUMMER_PR, "title", "content", "Seoul"));
        CommentResponse comment = commentService.createComment(
                post.getId(),
                2L,
                new CommentCreateRequest("owner comment")
        );

        commentService.deleteComment(comment.id(), 99L, UserRole.ADMIN);

        assertThat(commentRepository.findById(comment.id())).isEmpty();
    }

    private static class InMemoryCommentRepository implements CommentRepository {

        private final Map<Long, Comment> comments = new LinkedHashMap<>();
        private long nextId = 1L;

        @Override
        public Comment save(Comment comment) {
            if (comment.getId() == null) {
                setId(comment, nextId++);
            }
            comments.put(comment.getId(), comment);
            return comment;
        }

        @Override
        public Optional<Comment> findById(Long id) {
            return Optional.ofNullable(comments.get(id));
        }

        @Override
        public List<Comment> findByPostId(Long postId) {
            return comments.values()
                    .stream()
                    .filter(comment -> comment.getPostId().equals(postId))
                    .toList();
        }

        @Override
        public void delete(Comment comment) {
            comments.remove(comment.getId());
        }

        private void setId(Comment comment, Long id) {
            try {
                Field idField = Comment.class.getDeclaredField("id");
                idField.setAccessible(true);
                idField.set(comment, id);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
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
