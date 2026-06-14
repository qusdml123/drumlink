package com.drumlink.infra.persistence.performance;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.drumlink.domain.performance.PerformancePost;

public interface PerformancePostJpaRepository extends JpaRepository<PerformancePost, Long> {

    Optional<PerformancePost> findByPostId(Long postId);

    void deleteByPostId(Long postId);
}
