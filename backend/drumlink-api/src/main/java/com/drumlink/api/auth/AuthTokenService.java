package com.drumlink.api.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.drumlink.api.global.security.JwtAuthenticationClaims;
import com.drumlink.api.global.security.JwtTokenProvider;
import com.drumlink.domain.auth.RefreshToken;
import com.drumlink.domain.auth.RefreshTokenRepository;
import com.drumlink.domain.user.User;
import com.drumlink.domain.user.UserRepository;

@Service
public class AuthTokenService {

    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;

    public AuthTokenService(
            JwtTokenProvider jwtTokenProvider,
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository
    ) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public TokenPair issueTokens(User user) {
        String accessToken = jwtTokenProvider.createAccessToken(user);
        String refreshToken = issueRefreshToken(user);
        return new TokenPair(accessToken, refreshToken);
    }

    @Transactional
    public Optional<TokenPair> rotateRefreshToken(String rawRefreshToken) {
        if (!StringUtils.hasText(rawRefreshToken)) {
            return Optional.empty();
        }

        Optional<JwtAuthenticationClaims> claimsResult = jwtTokenProvider.validateRefreshToken(rawRefreshToken);
        if (claimsResult.isEmpty()) {
            return Optional.empty();
        }

        JwtAuthenticationClaims claims = claimsResult.get();
        Optional<RefreshToken> storedResult = refreshTokenRepository.findByTokenId(claims.tokenId());
        if (storedResult.isEmpty()) {
            revokeActiveTokens(claims.userId());
            return Optional.empty();
        }

        RefreshToken storedToken = storedResult.get();
        Instant now = Instant.now();
        String tokenHash = hash(rawRefreshToken);
        if (!storedToken.isActive(tokenHash, now)) {
            if (storedToken.isRevoked()) {
                revokeActiveTokens(storedToken.getUserId());
            }
            return Optional.empty();
        }

        Optional<User> userResult = userRepository.findById(storedToken.getUserId());
        if (userResult.isEmpty()) {
            storedToken.revoke(now);
            return Optional.empty();
        }

        User user = userResult.get();
        String accessToken = jwtTokenProvider.createAccessToken(user);
        String refreshToken = jwtTokenProvider.createRefreshToken(user);
        JwtAuthenticationClaims newRefreshClaims = jwtTokenProvider.validateRefreshToken(refreshToken)
                .orElseThrow(() -> new IllegalStateException("Created refresh token is invalid"));

        storedToken.rotate(newRefreshClaims.tokenId(), now);
        saveRefreshToken(user, refreshToken, newRefreshClaims);
        return Optional.of(new TokenPair(accessToken, refreshToken));
    }

    @Transactional
    public void revokeRefreshToken(String rawRefreshToken) {
        if (!StringUtils.hasText(rawRefreshToken)) {
            return;
        }

        jwtTokenProvider.validateRefreshToken(rawRefreshToken)
                .flatMap(claims -> refreshTokenRepository.findByTokenId(claims.tokenId()))
                .ifPresent(refreshToken -> refreshToken.revoke(Instant.now()));
    }

    private String issueRefreshToken(User user) {
        String refreshToken = jwtTokenProvider.createRefreshToken(user);
        JwtAuthenticationClaims claims = jwtTokenProvider.validateRefreshToken(refreshToken)
                .orElseThrow(() -> new IllegalStateException("Created refresh token is invalid"));
        saveRefreshToken(user, refreshToken, claims);
        return refreshToken;
    }

    private void saveRefreshToken(User user, String rawRefreshToken, JwtAuthenticationClaims claims) {
        refreshTokenRepository.save(RefreshToken.create(
                user.getId(),
                claims.tokenId(),
                hash(rawRefreshToken),
                Instant.ofEpochSecond(claims.expiresAtEpochSeconds())
        ));
    }

    private void revokeActiveTokens(Long userId) {
        Instant now = Instant.now();
        refreshTokenRepository.findActiveByUserId(userId)
                .forEach(refreshToken -> refreshToken.revoke(now));
    }

    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to hash refresh token", exception);
        }
    }

    public record TokenPair(String accessToken, String refreshToken) {
    }
}
