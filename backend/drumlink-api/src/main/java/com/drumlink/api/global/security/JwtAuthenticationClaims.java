package com.drumlink.api.global.security;

import com.drumlink.domain.user.UserRole;

public record JwtAuthenticationClaims(
        Long userId,
        UserRole role,
        String tokenType,
        String tokenId,
        long expiresAtEpochSeconds
) {
}
