package com.drumlink.domain.recruit;

import com.drumlink.common.entity.BaseTimeEntity;
import com.drumlink.domain.profile.AvailableDay;
import com.drumlink.domain.profile.Genre;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "recruit_posts")
public class RecruitPost extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "post_id", nullable = false, unique = true)
    private Long postId;

    @Column(name = "band_name", nullable = false, length = 100)
    private String bandName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Genre genre;

    @Column(nullable = false, length = 100)
    private String region;

    @Column(name = "required_career_years", nullable = false)
    private int requiredCareerYears;

    @Enumerated(EnumType.STRING)
    @Column(name = "practice_day", nullable = false, length = 20)
    private AvailableDay practiceDay;

    @Column(name = "contact_method", nullable = false, length = 255)
    private String contactMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "recruitment_status", nullable = false, length = 20)
    private RecruitmentStatus recruitmentStatus;

    protected RecruitPost() {
    }

    private RecruitPost(
            Long postId,
            String bandName,
            Genre genre,
            String region,
            int requiredCareerYears,
            AvailableDay practiceDay,
            String contactMethod
    ) {
        this.postId = postId;
        this.bandName = bandName;
        this.genre = genre;
        this.region = region;
        this.requiredCareerYears = requiredCareerYears;
        this.practiceDay = practiceDay;
        this.contactMethod = contactMethod;
        this.recruitmentStatus = RecruitmentStatus.OPEN;
    }

    public static RecruitPost create(
            Long postId,
            String bandName,
            Genre genre,
            String region,
            int requiredCareerYears,
            AvailableDay practiceDay,
            String contactMethod
    ) {
        return new RecruitPost(postId, bandName, genre, region, requiredCareerYears, practiceDay, contactMethod);
    }

    public void update(
            String bandName,
            Genre genre,
            String region,
            int requiredCareerYears,
            AvailableDay practiceDay,
            String contactMethod,
            RecruitmentStatus recruitmentStatus
    ) {
        this.bandName = bandName;
        this.genre = genre;
        this.region = region;
        this.requiredCareerYears = requiredCareerYears;
        this.practiceDay = practiceDay;
        this.contactMethod = contactMethod;
        this.recruitmentStatus = recruitmentStatus;
    }

    public void close() {
        this.recruitmentStatus = RecruitmentStatus.CLOSED;
    }

    public void reopen() {
        this.recruitmentStatus = RecruitmentStatus.OPEN;
    }

    public Long getId() {
        return id;
    }

    public Long getPostId() {
        return postId;
    }

    public String getBandName() {
        return bandName;
    }

    public Genre getGenre() {
        return genre;
    }

    public String getRegion() {
        return region;
    }

    public int getRequiredCareerYears() {
        return requiredCareerYears;
    }

    public AvailableDay getPracticeDay() {
        return practiceDay;
    }

    public String getContactMethod() {
        return contactMethod;
    }

    public RecruitmentStatus getRecruitmentStatus() {
        return recruitmentStatus;
    }
}
