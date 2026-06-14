package com.drumlink.api.post;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.drumlink.api.post.dto.PostCreateRequest;
import com.drumlink.api.post.dto.PostResponse;
import com.drumlink.api.post.dto.PostUpdateRequest;
import com.drumlink.common.exception.BusinessException;
import com.drumlink.common.exception.ErrorCode;
import com.drumlink.domain.post.Post;
import com.drumlink.domain.post.PostCategory;
import com.drumlink.domain.post.PostRepository;
import com.drumlink.domain.user.UserRole;

@Service
public class PostService {

    private final PostRepository postRepository;

    public PostService(PostRepository postRepository) {
        this.postRepository = postRepository;
    }

    @Transactional
    public PostResponse createPost(Long userId, PostCreateRequest request) {
        Post post = Post.create(
                userId,
                request.category(),
                request.title(),
                request.content(),
                normalizeRegion(request.region())
        );
        return PostResponse.from(postRepository.save(post));
    }

    @Transactional(readOnly = true)
    public List<PostResponse> searchPosts(PostCategory category, String region) {
        return postRepository.search(category, normalizeRegion(region))
                .stream()
                .map(PostResponse::from)
                .toList();
    }

    @Transactional
    public PostResponse getPost(Long postId) {
        Post post = getPostOrThrow(postId);
        post.increaseViewCount();
        return PostResponse.from(post);
    }

    @Transactional
    public PostResponse updatePost(Long postId, Long userId, UserRole role, PostUpdateRequest request) {
        Post post = getPostOrThrow(postId);
        validateOwnerOrAdmin(post, userId, role);

        post.update(request.title(), request.content(), normalizeRegion(request.region()));
        return PostResponse.from(post);
    }

    @Transactional
    public void deletePost(Long postId, Long userId, UserRole role) {
        Post post = getPostOrThrow(postId);
        validateOwnerOrAdmin(post, userId, role);

        postRepository.delete(post);
    }

    private Post getPostOrThrow(Long postId) {
        return postRepository.findById(postId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Post not found"));
    }

    private void validateOwnerOrAdmin(Post post, Long userId, UserRole role) {
        if (post.getUserId().equals(userId) || role == UserRole.ADMIN) {
            return;
        }

        throw new BusinessException(ErrorCode.FORBIDDEN, "Only the owner or admin can modify this post");
    }

    private String normalizeRegion(String region) {
        return StringUtils.hasText(region) ? region.trim() : null;
    }
}
