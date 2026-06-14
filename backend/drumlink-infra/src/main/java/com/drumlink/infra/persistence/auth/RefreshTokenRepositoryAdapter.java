package com.drumlink.infra.persistence.auth;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.drumlink.domain.auth.RefreshToken;
import com.drumlink.domain.auth.RefreshTokenRepository;

@Repository
public class RefreshTokenRepositoryAdapter implements RefreshTokenRepository {

    private final RefreshTokenJpaRepository refreshTokenJpaRepository;

    public RefreshTokenRepositoryAdapter(RefreshTokenJpaRepository refreshTokenJpaRepository) {
        this.refreshTokenJpaRepository = refreshTokenJpaRepository;
    }

    @Override
    public RefreshToken save(RefreshToken refreshToken) {
        return refreshTokenJpaRepository.save(refreshToken);
    }

    @Override
    public Optional<RefreshToken> findByTokenId(String tokenId) {
        return refreshTokenJpaRepository.findByTokenId(tokenId);
    }

    @Override
    public List<RefreshToken> findActiveByUserId(Long userId) {
        return refreshTokenJpaRepository.findByUserIdAndRevokedAtIsNull(userId);
    }
}
