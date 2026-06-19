package com.drumlink.api.comment;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.drumlink.api.comment.dto.CommentCreateRequest;
import com.drumlink.api.comment.dto.CommentResponse;
import com.drumlink.common.exception.BusinessException;
import com.drumlink.common.exception.ErrorCode;
import com.drumlink.domain.comment.Comment;
import com.drumlink.domain.comment.CommentRepository;
import com.drumlink.domain.post.PostRepository;
import com.drumlink.domain.user.UserRole;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;

    public CommentService(CommentRepository commentRepository, PostRepository postRepository) {
        this.commentRepository = commentRepository;
        this.postRepository = postRepository;
    }

    @Transactional
    public CommentResponse createComment(Long postId, Long userId, CommentCreateRequest request) {
        validatePostExists(postId);
        Comment comment = Comment.create(postId, userId, request.content());
        return CommentResponse.from(commentRepository.save(comment));
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> getComments(Long postId) {
        validatePostExists(postId);
        return commentRepository.findByPostId(postId)
                .stream()
                .map(CommentResponse::from)
                .toList();
    }

    @Transactional
    public void deleteComment(Long commentId, Long userId, UserRole role) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Comment not found"));
        validateOwnerOrAdmin(comment, userId, role);
        commentRepository.delete(comment);
    }

    private void validatePostExists(Long postId) {
        if (postRepository.findById(postId).isEmpty()) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Post not found");
        }
    }

    private void validateOwnerOrAdmin(Comment comment, Long userId, UserRole role) {
        if (comment.getUserId().equals(userId) || role == UserRole.ADMIN) {
            return;
        }

        throw new BusinessException(ErrorCode.FORBIDDEN, "Only the owner or admin can delete this comment");
    }
}
