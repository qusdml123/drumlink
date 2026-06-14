package com.drumlink.infra.persistence.post;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.drumlink.domain.post.Post;
import com.drumlink.domain.post.PostCategory;

public interface PostJpaRepository extends JpaRepository<Post, Long> {

    List<Post> findByCategory(PostCategory category);

    @Query("""
            select post
            from Post post
            where (:category is null or post.category = :category)
              and (:region is null or post.region = :region)
            order by post.id desc
            """)
    List<Post> search(
            @Param("category") PostCategory category,
            @Param("region") String region
    );
}
