package com.drumlink.infra.persistence.performance;

import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.drumlink.domain.performance.PerformancePost;
import com.drumlink.domain.performance.PerformancePostRepository;

@Repository
public class PerformancePostRepositoryAdapter implements PerformancePostRepository {

    private final PerformancePostJpaRepository performancePostJpaRepository;

    public PerformancePostRepositoryAdapter(PerformancePostJpaRepository performancePostJpaRepository) {
        this.performancePostJpaRepository = performancePostJpaRepository;
    }

    @Override
    public PerformancePost save(PerformancePost performancePost) {
        return performancePostJpaRepository.save(performancePost);
    }

    @Override
    public Optional<PerformancePost> findByPostId(Long postId) {
        return performancePostJpaRepository.findByPostId(postId);
    }

    @Override
    public void deleteByPostId(Long postId) {
        performancePostJpaRepository.deleteByPostId(postId);
    }
}
