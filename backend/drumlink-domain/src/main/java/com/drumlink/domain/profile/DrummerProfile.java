package com.drumlink.domain.profile;

import java.util.LinkedHashSet;
import java.util.Set;

import com.drumlink.common.entity.BaseTimeEntity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "drummer_profiles")
public class DrummerProfile extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(nullable = false, length = 100)
    private String region;

    @Column(name = "career_years", nullable = false)
    private int careerYears;

    @ElementCollection
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "drummer_profile_genres", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "genre", nullable = false, length = 30)
    private Set<Genre> genres = new LinkedHashSet<>();

    @Column(columnDefinition = "text")
    private String introduction;

    @Column(name = "youtube_url", length = 500)
    private String youtubeUrl;

    @Column(name = "instagram_url", length = 500)
    private String instagramUrl;

    @ElementCollection
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "drummer_profile_available_days", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "available_day", nullable = false, length = 20)
    private Set<AvailableDay> availableDays = new LinkedHashSet<>();

    @Column(name = "is_public", nullable = false)
    private boolean isPublic;

    protected DrummerProfile() {
    }

    private DrummerProfile(
            Long userId,
            String region,
            int careerYears,
            Set<Genre> genres,
            String introduction,
            String youtubeUrl,
            String instagramUrl,
            Set<AvailableDay> availableDays,
            boolean isPublic
    ) {
        this.userId = userId;
        this.region = region;
        this.careerYears = careerYears;
        this.genres = new LinkedHashSet<>(genres);
        this.introduction = introduction;
        this.youtubeUrl = youtubeUrl;
        this.instagramUrl = instagramUrl;
        this.availableDays = new LinkedHashSet<>(availableDays);
        this.isPublic = isPublic;
    }

    public static DrummerProfile create(
            Long userId,
            String region,
            int careerYears,
            Set<Genre> genres,
            String introduction,
            String youtubeUrl,
            String instagramUrl,
            Set<AvailableDay> availableDays,
            boolean isPublic
    ) {
        return new DrummerProfile(
                userId,
                region,
                careerYears,
                genres,
                introduction,
                youtubeUrl,
                instagramUrl,
                availableDays,
                isPublic);
    }

    public void update(
            String region,
            int careerYears,
            Set<Genre> genres,
            String introduction,
            String youtubeUrl,
            String instagramUrl,
            Set<AvailableDay> availableDays,
            boolean isPublic
    ) {
        this.region = region;
        this.careerYears = careerYears;
        this.genres = new LinkedHashSet<>(genres);
        this.introduction = introduction;
        this.youtubeUrl = youtubeUrl;
        this.instagramUrl = instagramUrl;
        this.availableDays = new LinkedHashSet<>(availableDays);
        this.isPublic = isPublic;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getRegion() {
        return region;
    }

    public int getCareerYears() {
        return careerYears;
    }

    public Set<Genre> getGenres() {
        return Set.copyOf(genres);
    }

    public String getIntroduction() {
        return introduction;
    }

    public String getYoutubeUrl() {
        return youtubeUrl;
    }

    public String getInstagramUrl() {
        return instagramUrl;
    }

    public Set<AvailableDay> getAvailableDays() {
        return Set.copyOf(availableDays);
    }

    public boolean isPublic() {
        return isPublic;
    }
}
