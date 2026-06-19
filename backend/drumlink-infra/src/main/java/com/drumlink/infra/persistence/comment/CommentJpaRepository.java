package com.drumlink.infra.persistence.comment;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.drumlink.domain.comment.Comment;

public interface CommentJpaRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByPostIdOrderByIdAsc(Long postId);
}
