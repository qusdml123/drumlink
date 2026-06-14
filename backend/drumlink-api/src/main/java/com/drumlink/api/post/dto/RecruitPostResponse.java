package com.drumlink.api.post.dto;

import com.drumlink.domain.profile.AvailableDay;
import com.drumlink.domain.profile.Genre;
import com.drumlink.domain.recruit.RecruitPost;
import com.drumlink.domain.recruit.RecruitmentStatus;

public record RecruitPostResponse(
        Long id,
        String bandName,
        Genre genre,
        String region,
        int requiredCareerYears,
        AvailableDay practiceDay,
        String contactMethod,
        RecruitmentStatus recruitmentStatus
) {

    public static RecruitPostResponse from(RecruitPost recruitPost) {
        return new RecruitPostResponse(
                recruitPost.getId(),
                recruitPost.getBandName(),
                recruitPost.getGenre(),
                recruitPost.getRegion(),
                recruitPost.getRequiredCareerYears(),
                recruitPost.getPracticeDay(),
                recruitPost.getContactMethod(),
                recruitPost.getRecruitmentStatus()
        );
    }
}
