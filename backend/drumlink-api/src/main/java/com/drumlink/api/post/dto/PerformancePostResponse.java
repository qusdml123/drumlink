package com.drumlink.api.post.dto;

import java.time.LocalDateTime;

import com.drumlink.domain.performance.PerformancePost;

public record PerformancePostResponse(
        Long id,
        LocalDateTime performanceDate,
        String venue,
        Integer ticketPrice,
        String posterImageUrl
) {

    public static PerformancePostResponse from(PerformancePost performancePost) {
        return new PerformancePostResponse(
                performancePost.getId(),
                performancePost.getPerformanceDate(),
                performancePost.getVenue(),
                performancePost.getTicketPrice(),
                performancePost.getPosterImageUrl()
        );
    }
}
