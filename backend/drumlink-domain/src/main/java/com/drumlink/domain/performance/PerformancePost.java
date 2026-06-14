package com.drumlink.domain.performance;

import java.time.LocalDateTime;

import com.drumlink.common.entity.BaseTimeEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "performance_posts")
public class PerformancePost extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "post_id", nullable = false, unique = true)
    private Long postId;

    @Column(name = "performance_date", nullable = false)
    private LocalDateTime performanceDate;

    @Column(nullable = false, length = 200)
    private String venue;

    @Column(name = "ticket_price")
    private Integer ticketPrice;

    @Column(name = "poster_image_url", length = 500)
    private String posterImageUrl;

    protected PerformancePost() {
    }

    private PerformancePost(
            Long postId,
            LocalDateTime performanceDate,
            String venue,
            Integer ticketPrice,
            String posterImageUrl
    ) {
        this.postId = postId;
        this.performanceDate = performanceDate;
        this.venue = venue;
        this.ticketPrice = ticketPrice;
        this.posterImageUrl = posterImageUrl;
    }

    public static PerformancePost create(
            Long postId,
            LocalDateTime performanceDate,
            String venue,
            Integer ticketPrice,
            String posterImageUrl
    ) {
        return new PerformancePost(postId, performanceDate, venue, ticketPrice, posterImageUrl);
    }

    public void update(
            LocalDateTime performanceDate,
            String venue,
            Integer ticketPrice,
            String posterImageUrl
    ) {
        this.performanceDate = performanceDate;
        this.venue = venue;
        this.ticketPrice = ticketPrice;
        this.posterImageUrl = posterImageUrl;
    }

    public Long getId() {
        return id;
    }

    public Long getPostId() {
        return postId;
    }

    public LocalDateTime getPerformanceDate() {
        return performanceDate;
    }

    public String getVenue() {
        return venue;
    }

    public Integer getTicketPrice() {
        return ticketPrice;
    }

    public String getPosterImageUrl() {
        return posterImageUrl;
    }
}
