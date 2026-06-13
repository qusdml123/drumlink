package com.drumlink.domain.post;

import com.drumlink.common.entity.BaseTimeEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "posts")
public class Post extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PostCategory category;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Column(length = 100)
    private String region;

    @Column(name = "view_count", nullable = false)
    private long viewCount;

    protected Post() {
    }

    private Post(Long userId, PostCategory category, String title, String content, String region) {
        this.userId = userId;
        this.category = category;
        this.title = title;
        this.content = content;
        this.region = region;
        this.viewCount = 0L;
    }

    public static Post create(Long userId, PostCategory category, String title, String content, String region) {
        return new Post(userId, category, title, content, region);
    }

    public void update(String title, String content, String region) {
        this.title = title;
        this.content = content;
        this.region = region;
    }

    public void increaseViewCount() {
        this.viewCount++;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public PostCategory getCategory() {
        return category;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public String getRegion() {
        return region;
    }

    public long getViewCount() {
        return viewCount;
    }
}
