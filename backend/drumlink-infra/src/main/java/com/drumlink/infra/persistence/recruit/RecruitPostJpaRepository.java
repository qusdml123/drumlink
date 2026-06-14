package com.drumlink.infra.persistence.recruit;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.drumlink.domain.recruit.RecruitPost;
import com.drumlink.domain.recruit.RecruitmentStatus;

public interface RecruitPostJpaRepository extends JpaRepository<RecruitPost, Long> {

    Optional<RecruitPost> findByPostId(Long postId);

    List<RecruitPost> findByRecruitmentStatus(RecruitmentStatus recruitmentStatus);

    void deleteByPostId(Long postId);
}
