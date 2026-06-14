package com.drumlink.domain.performance;

import java.util.Optional;

public interface PerformancePostRepository {

    PerformancePost save(PerformancePost performancePost);

    Optional<PerformancePost> findByPostId(Long postId);

    void deleteByPostId(Long postId);
}
