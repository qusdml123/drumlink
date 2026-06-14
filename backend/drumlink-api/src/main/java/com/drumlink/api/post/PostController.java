package com.drumlink.api.post;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drumlink.api.global.security.CurrentUserPrincipal;
import com.drumlink.api.post.dto.PostCreateRequest;
import com.drumlink.api.post.dto.PostResponse;
import com.drumlink.api.post.dto.PostUpdateRequest;
import com.drumlink.common.response.ApiResponse;
import com.drumlink.domain.post.PostCategory;

import jakarta.validation.Valid;

@RestController
@Validated
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @PostMapping
    public ApiResponse<PostResponse> createPost(
            @AuthenticationPrincipal CurrentUserPrincipal principal,
            @Valid @RequestBody PostCreateRequest request
    ) {
        return ApiResponse.success(postService.createPost(principal.id(), request));
    }

    @GetMapping
    public ApiResponse<List<PostResponse>> searchPosts(
            @RequestParam(required = false) PostCategory category,
            @RequestParam(required = false) String region
    ) {
        return ApiResponse.success(postService.searchPosts(category, region));
    }

    @GetMapping("/{postId}")
    public ApiResponse<PostResponse> getPost(@PathVariable Long postId) {
        return ApiResponse.success(postService.getPost(postId));
    }

    @PutMapping("/{postId}")
    public ApiResponse<PostResponse> updatePost(
            @PathVariable Long postId,
            @AuthenticationPrincipal CurrentUserPrincipal principal,
            @Valid @RequestBody PostUpdateRequest request
    ) {
        return ApiResponse.success(postService.updatePost(postId, principal.id(), principal.role(), request));
    }

    @DeleteMapping("/{postId}")
    public ApiResponse<Void> deletePost(
            @PathVariable Long postId,
            @AuthenticationPrincipal CurrentUserPrincipal principal
    ) {
        postService.deletePost(postId, principal.id(), principal.role());
        return ApiResponse.empty();
    }
}
