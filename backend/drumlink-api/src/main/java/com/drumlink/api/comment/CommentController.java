package com.drumlink.api.comment;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drumlink.api.comment.dto.CommentCreateRequest;
import com.drumlink.api.comment.dto.CommentResponse;
import com.drumlink.api.global.security.CurrentUserPrincipal;
import com.drumlink.common.response.ApiResponse;

import jakarta.validation.Valid;

@RestController
@Validated
@RequestMapping("/api")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @PostMapping("/posts/{postId}/comments")
    public ApiResponse<CommentResponse> createComment(
            @PathVariable Long postId,
            @AuthenticationPrincipal CurrentUserPrincipal principal,
            @Valid @RequestBody CommentCreateRequest request
    ) {
        return ApiResponse.success(commentService.createComment(postId, principal.id(), request));
    }

    @GetMapping("/posts/{postId}/comments")
    public ApiResponse<List<CommentResponse>> getComments(@PathVariable Long postId) {
        return ApiResponse.success(commentService.getComments(postId));
    }

    @DeleteMapping("/comments/{commentId}")
    public ApiResponse<Void> deleteComment(
            @PathVariable Long commentId,
            @AuthenticationPrincipal CurrentUserPrincipal principal
    ) {
        commentService.deleteComment(commentId, principal.id(), principal.role());
        return ApiResponse.empty();
    }
}
