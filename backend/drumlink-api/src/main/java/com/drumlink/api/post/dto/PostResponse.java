package com.drumlink.api.post.dto;

import java.time.LocalDateTime;

import com.drumlink.domain.performance.PerformancePost;
import com.drumlink.domain.post.Post;
import com.drumlink.domain.post.PostCategory;
import com.drumlink.domain.recruit.RecruitPost;

public record PostResponse(
        Long id,
        Long userId,
        PostCategory category,
        String title,
        String content,
        String region,
        long viewCount,
        PerformancePostResponse performance,
        RecruitPostResponse recruit,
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
                null,
                null,
                post.getCreatedAt(),
                post.getUpdatedAt()
        );
    }

    public static PostResponse from(Post post, PerformancePost performancePost, RecruitPost recruitPost) {
        return new PostResponse(
                post.getId(),
                post.getUserId(),
                post.getCategory(),
                post.getTitle(),
                post.getContent(),
                post.getRegion(),
                post.getViewCount(),
                performancePost == null ? null : PerformancePostResponse.from(performancePost),
                recruitPost == null ? null : RecruitPostResponse.from(recruitPost),
                post.getCreatedAt(),
                post.getUpdatedAt()
        );
    }
}
