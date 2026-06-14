package com.drumlink.api.post;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.drumlink.api.post.dto.PostCreateRequest;
import com.drumlink.api.post.dto.PostResponse;
import com.drumlink.api.post.dto.PostUpdateRequest;
import com.drumlink.api.post.dto.RecruitPostRequest;
import com.drumlink.common.exception.BusinessException;
import com.drumlink.common.exception.ErrorCode;
import com.drumlink.domain.performance.PerformancePost;
import com.drumlink.domain.performance.PerformancePostRepository;
import com.drumlink.domain.post.Post;
import com.drumlink.domain.post.PostCategory;
import com.drumlink.domain.post.PostRepository;
import com.drumlink.domain.recruit.RecruitPost;
import com.drumlink.domain.recruit.RecruitPostRepository;
import com.drumlink.domain.recruit.RecruitmentStatus;
import com.drumlink.domain.user.UserRole;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final PerformancePostRepository performancePostRepository;
    private final RecruitPostRepository recruitPostRepository;

    public PostService(
            PostRepository postRepository,
            PerformancePostRepository performancePostRepository,
            RecruitPostRepository recruitPostRepository
    ) {
        this.postRepository = postRepository;
        this.performancePostRepository = performancePostRepository;
        this.recruitPostRepository = recruitPostRepository;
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
        Post savedPost = postRepository.save(post);

        if (request.category() == PostCategory.PERFORMANCE) {
            validatePerformanceRequest(request.performance());
            performancePostRepository.save(PerformancePost.create(
                    savedPost.getId(),
                    request.performance().performanceDate(),
                    request.performance().venue(),
                    request.performance().ticketPrice(),
                    request.performance().posterImageUrl()
            ));
        }

        if (request.category() == PostCategory.RECRUIT) {
            validateRecruitRequest(request.recruit());
            RecruitPostRequest recruit = request.recruit();
            RecruitPost recruitPost = RecruitPost.create(
                    savedPost.getId(),
                    recruit.bandName(),
                    recruit.genre(),
                    recruit.region(),
                    recruit.requiredCareerYears(),
                    recruit.practiceDay(),
                    recruit.contactMethod()
            );
            if (recruit.recruitmentStatus() == RecruitmentStatus.CLOSED) {
                recruitPost.close();
            }
            recruitPostRepository.save(recruitPost);
        }

        return toResponse(savedPost);
    }

    @Transactional(readOnly = true)
    public List<PostResponse> searchPosts(PostCategory category, String region) {
        return postRepository.search(category, normalizeRegion(region))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public PostResponse getPost(Long postId) {
        Post post = getPostOrThrow(postId);
        post.increaseViewCount();
        return toResponse(post);
    }

    @Transactional
    public PostResponse updatePost(Long postId, Long userId, UserRole role, PostUpdateRequest request) {
        Post post = getPostOrThrow(postId);
        validateOwnerOrAdmin(post, userId, role);

        post.update(request.title(), request.content(), normalizeRegion(request.region()));
        updateCategoryDetail(post, request);
        return toResponse(post);
    }

    @Transactional
    public void deletePost(Long postId, Long userId, UserRole role) {
        Post post = getPostOrThrow(postId);
        validateOwnerOrAdmin(post, userId, role);

        performancePostRepository.deleteByPostId(postId);
        recruitPostRepository.deleteByPostId(postId);
        postRepository.delete(post);
    }

    private void updateCategoryDetail(Post post, PostUpdateRequest request) {
        if (post.getCategory() == PostCategory.PERFORMANCE) {
            validatePerformanceRequest(request.performance());
            PerformancePost performancePost = performancePostRepository.findByPostId(post.getId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Performance post detail not found"));
            performancePost.update(
                    request.performance().performanceDate(),
                    request.performance().venue(),
                    request.performance().ticketPrice(),
                    request.performance().posterImageUrl()
            );
            return;
        }

        if (post.getCategory() == PostCategory.RECRUIT) {
            validateRecruitRequest(request.recruit());
            RecruitPost recruitPost = recruitPostRepository.findByPostId(post.getId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Recruit post detail not found"));
            RecruitPostRequest recruit = request.recruit();
            recruitPost.update(
                    recruit.bandName(),
                    recruit.genre(),
                    recruit.region(),
                    recruit.requiredCareerYears(),
                    recruit.practiceDay(),
                    recruit.contactMethod(),
                    recruit.recruitmentStatus() == null ? RecruitmentStatus.OPEN : recruit.recruitmentStatus()
            );
        }
    }

    private PostResponse toResponse(Post post) {
        PerformancePost performancePost = performancePostRepository.findByPostId(post.getId()).orElse(null);
        RecruitPost recruitPost = recruitPostRepository.findByPostId(post.getId()).orElse(null);
        return PostResponse.from(post, performancePost, recruitPost);
    }

    private void validatePerformanceRequest(Object performance) {
        if (performance == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE, "Performance detail is required");
        }
    }

    private void validateRecruitRequest(RecruitPostRequest recruit) {
        if (recruit == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE, "Recruit detail is required");
        }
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
