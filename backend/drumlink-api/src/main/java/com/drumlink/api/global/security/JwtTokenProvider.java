package com.drumlink.api.global.security;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Component;

import com.drumlink.domain.user.User;
import com.drumlink.domain.user.UserRole;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtTokenProvider {

    private final JwtProperties jwtProperties;

    public JwtTokenProvider(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    public String createAccessToken(User user) {
        return createToken(user, "access", jwtProperties.getAccessTokenExpirationSeconds());
    }

    public String createRefreshToken(User user) {
        return createToken(user, "refresh", jwtProperties.getRefreshTokenExpirationSeconds());
    }

    public Optional<JwtAuthenticationClaims> validateAccessToken(String token) {
        return validateToken(token)
                .filter(claims -> "access".equals(claims.tokenType()));
    }

    public Optional<JwtAuthenticationClaims> validateRefreshToken(String token) {
        return validateToken(token)
                .filter(claims -> "refresh".equals(claims.tokenType()));
    }

    private String createToken(User user, String tokenType, long expirationSeconds) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(expirationSeconds);

        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .claim("role", user.getRole().name())
                .claim("typ", tokenType)
                .signWith(signingKey())
                .compact();
    }

    private Optional<JwtAuthenticationClaims> validateToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Long userId = Long.valueOf(claims.getSubject());
            UserRole role = UserRole.valueOf(claims.get("role", String.class));
            String tokenType = claims.get("typ", String.class);
            String tokenId = claims.getId();
            long expiresAt = claims.getExpiration().toInstant().getEpochSecond();
            return Optional.of(new JwtAuthenticationClaims(userId, role, tokenType, tokenId, expiresAt));
        } catch (JwtException | IllegalArgumentException | NullPointerException exception) {
            return Optional.empty();
        }
    }

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
    }
}
