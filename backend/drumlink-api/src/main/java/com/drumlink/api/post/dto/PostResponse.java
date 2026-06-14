package com.drumlink.api.post.dto;

import java.time.LocalDateTime;

import com.drumlink.domain.post.Post;
import com.drumlink.domain.post.PostCategory;

public record PostResponse(
        Long id,
        Long userId,
        PostCategory category,
        String title,
        String content,
        String region,
        long viewCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static PostResponse from(Post post) {
        return new PostResponse(
                post.getId(),
                post.getUserId(),
                post.getCategory(),
                post.getTitle(),
                post.getContent(),
                post.getRegion(),
                post.getViewCount(),
                post.getCreatedAt(),
                post.getUpdatedAt()
        );
    }
}
