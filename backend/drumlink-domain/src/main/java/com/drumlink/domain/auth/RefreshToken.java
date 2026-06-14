package com.drumlink.domain.auth;

import java.time.Instant;

import com.drumlink.common.entity.BaseTimeEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(
        name = "refresh_tokens",
        indexes = {
                @Index(name = "idx_refresh_tokens_user_id", columnList = "user_id"),
                @Index(name = "idx_refresh_tokens_token_id", columnList = "token_id", unique = true)
        }
)
public class RefreshToken extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "token_id", nullable = false, unique = true, length = 100)
    private String tokenId;

    @Column(name = "token_hash", nullable = false, length = 100)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "replaced_by_token_id", length = 100)
    private String replacedByTokenId;

    protected RefreshToken() {
    }

    private RefreshToken(Long userId, String tokenId, String tokenHash, Instant expiresAt) {
        this.userId = userId;
        this.tokenId = tokenId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
    }

    public static RefreshToken create(Long userId, String tokenId, String tokenHash, Instant expiresAt) {
        return new RefreshToken(userId, tokenId, tokenHash, expiresAt);
    }

    public boolean isActive(String tokenHash, Instant now) {
        return revokedAt == null && expiresAt.isAfter(now) && this.tokenHash.equals(tokenHash);
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public void rotate(String replacedByTokenId, Instant now) {
        this.revokedAt = now;
        this.replacedByTokenId = replacedByTokenId;
    }

    public void revoke(Instant now) {
        this.revokedAt = now;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getTokenId() {
        return tokenId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public String getReplacedByTokenId() {
        return replacedByTokenId;
    }
}
