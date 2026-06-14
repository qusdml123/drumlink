package com.drumlink.domain.auth;

import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository {

    RefreshToken save(RefreshToken refreshToken);

    Optional<RefreshToken> findByTokenId(String tokenId);

    List<RefreshToken> findActiveByUserId(Long userId);
}
