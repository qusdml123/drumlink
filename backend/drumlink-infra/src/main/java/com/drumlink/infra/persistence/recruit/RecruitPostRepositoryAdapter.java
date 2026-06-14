package com.drumlink.infra.persistence.recruit;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.drumlink.domain.recruit.RecruitPost;
import com.drumlink.domain.recruit.RecruitPostRepository;
import com.drumlink.domain.recruit.RecruitmentStatus;

@Repository
public class RecruitPostRepositoryAdapter implements RecruitPostRepository {

    private final RecruitPostJpaRepository recruitPostJpaRepository;

    public RecruitPostRepositoryAdapter(RecruitPostJpaRepository recruitPostJpaRepository) {
        this.recruitPostJpaRepository = recruitPostJpaRepository;
    }

    @Override
    public RecruitPost save(RecruitPost recruitPost) {
        return recruitPostJpaRepository.save(recruitPost);
    }

    @Override
    public Optional<RecruitPost> findById(Long id) {
        return recruitPostJpaRepository.findById(id);
    }

    @Override
    public Optional<RecruitPost> findByPostId(Long postId) {
        return recruitPostJpaRepository.findByPostId(postId);
    }

    @Override
    public List<RecruitPost> findByRecruitmentStatus(RecruitmentStatus recruitmentStatus) {
        return recruitPostJpaRepository.findByRecruitmentStatus(recruitmentStatus);
    }

    @Override
    public void deleteByPostId(Long postId) {
        recruitPostJpaRepository.deleteByPostId(postId);
    }
}
