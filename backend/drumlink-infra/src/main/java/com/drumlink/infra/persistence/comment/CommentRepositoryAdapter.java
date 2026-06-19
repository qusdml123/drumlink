package com.drumlink.infra.persistence.comment;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.drumlink.domain.comment.Comment;
import com.drumlink.domain.comment.CommentRepository;

@Repository
public class CommentRepositoryAdapter implements CommentRepository {

    private final CommentJpaRepository commentJpaRepository;

    public CommentRepositoryAdapter(CommentJpaRepository commentJpaRepository) {
        this.commentJpaRepository = commentJpaRepository;
    }

    @Override
    public Comment save(Comment comment) {
        return commentJpaRepository.save(comment);
    }

    @Override
    public Optional<Comment> findById(Long id) {
        return commentJpaRepository.findById(id);
    }

    @Override
    public List<Comment> findByPostId(Long postId) {
        return commentJpaRepository.findByPostIdOrderByIdAsc(postId);
    }

    @Override
    public void delete(Comment comment) {
        commentJpaRepository.delete(comment);
    }
}
