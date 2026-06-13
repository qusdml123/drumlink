package com.drumlink.infra.persistence.post;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.drumlink.domain.post.Post;
import com.drumlink.domain.post.PostCategory;

public interface PostJpaRepository extends JpaRepository<Post, Long> {

    List<Post> findByCategory(PostCategory category);
}
