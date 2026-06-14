package com.drumlink.domain.recruit;

import java.util.List;
import java.util.Optional;

public interface RecruitPostRepository {

    RecruitPost save(RecruitPost recruitPost);

    Optional<RecruitPost> findById(Long id);

    Optional<RecruitPost> findByPostId(Long postId);

    List<RecruitPost> findByRecruitmentStatus(RecruitmentStatus recruitmentStatus);

    void deleteByPostId(Long postId);
}
