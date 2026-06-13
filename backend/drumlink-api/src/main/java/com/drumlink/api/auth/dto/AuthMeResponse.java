package com.drumlink.api.auth.dto;

import com.drumlink.domain.user.OAuthProvider;
import com.drumlink.domain.user.UserRole;

public record AuthMeResponse(
        Long id,
        String email,
        OAuthProvider provider,
        String providerId,
        String nickname,
        UserRole role
) {
}
