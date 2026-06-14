package com.drumlink.api.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drumlink.api.global.security.JwtProperties;
import com.drumlink.api.global.security.JwtTokenProvider;
import com.drumlink.domain.auth.RefreshToken;
import com.drumlink.domain.auth.RefreshTokenRepository;
import com.drumlink.domain.user.OAuthProvider;
import com.drumlink.domain.user.User;
import com.drumlink.domain.user.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

class AuthTokenServiceTest {

    private InMemoryRefreshTokenRepository refreshTokenRepository;
    private AuthTokenService authTokenService;
    private User user;

    @BeforeEach
    void setUp() {
        JwtProperties jwtProperties = new JwtProperties();
        jwtProperties.setSecret("test-secret-that-is-long-enough-for-refresh-token-rotation");
        jwtProperties.setAccessTokenExpirationSeconds(1800);
        jwtProperties.setRefreshTokenExpirationSeconds(1209600);

        user = User.createKakaoUser("kakao-1", "user@example.com", "tester");
        setId(user, 1L);

        InMemoryUserRepository userRepository = new InMemoryUserRepository(user);
        refreshTokenRepository = new InMemoryRefreshTokenRepository();
        authTokenService = new AuthTokenService(
                new JwtTokenProvider(jwtProperties, new ObjectMapper()),
                refreshTokenRepository,
                userRepository
        );
    }

    @Test
    void issueTokensStoresRefreshToken() {
        AuthTokenService.TokenPair tokenPair = authTokenService.issueTokens(user);

        assertThat(tokenPair.accessToken()).isNotBlank();
        assertThat(tokenPair.refreshToken()).isNotBlank();
        assertThat(refreshTokenRepository.tokens).hasSize(1);
        assertThat(refreshTokenRepository.findActiveByUserId(user.getId())).hasSize(1);
    }

    @Test
    void rotateRefreshTokenRevokesOldTokenAndStoresNewToken() {
        AuthTokenService.TokenPair issued = authTokenService.issueTokens(user);

        Optional<AuthTokenService.TokenPair> rotated = authTokenService.rotateRefreshToken(issued.refreshToken());

        assertThat(rotated).isPresent();
        assertThat(rotated.get().refreshToken()).isNotEqualTo(issued.refreshToken());
        assertThat(refreshTokenRepository.tokens).hasSize(2);
        assertThat(refreshTokenRepository.findActiveByUserId(user.getId())).hasSize(1);
    }

    @Test
    void reusedRefreshTokenRevokesActiveTokensForUser() {
        AuthTokenService.TokenPair issued = authTokenService.issueTokens(user);
        Optional<AuthTokenService.TokenPair> rotated = authTokenService.rotateRefreshToken(issued.refreshToken());

        Optional<AuthTokenService.TokenPair> reused = authTokenService.rotateRefreshToken(issued.refreshToken());

        assertThat(rotated).isPresent();
        assertThat(reused).isEmpty();
        assertThat(refreshTokenRepository.findActiveByUserId(user.getId())).isEmpty();
    }

    @Test
    void revokeRefreshTokenRevokesStoredToken() {
        AuthTokenService.TokenPair issued = authTokenService.issueTokens(user);

        authTokenService.revokeRefreshToken(issued.refreshToken());

        assertThat(refreshTokenRepository.findActiveByUserId(user.getId())).isEmpty();
    }

    private static void setId(User user, Long id) {
        try {
            Field idField = User.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(user, id);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static class InMemoryUserRepository implements UserRepository {

        private final User user;

        private InMemoryUserRepository(User user) {
            this.user = user;
        }

        @Override
        public User save(User user) {
            return user;
        }

        @Override
        public Optional<User> findById(Long id) {
            return user.getId().equals(id) ? Optional.of(user) : Optional.empty();
        }

        @Override
        public Optional<User> findByProviderAndProviderId(OAuthProvider provider, String providerId) {
            return Optional.empty();
        }
    }

    private static class InMemoryRefreshTokenRepository implements RefreshTokenRepository {

        private final Map<String, RefreshToken> tokens = new LinkedHashMap<>();

        @Override
        public RefreshToken save(RefreshToken refreshToken) {
            tokens.put(refreshToken.getTokenId(), refreshToken);
            return refreshToken;
        }

        @Override
        public Optional<RefreshToken> findByTokenId(String tokenId) {
            return Optional.ofNullable(tokens.get(tokenId));
        }

        @Override
        public List<RefreshToken> findActiveByUserId(Long userId) {
            return tokens.values()
                    .stream()
                    .filter(refreshToken -> refreshToken.getUserId().equals(userId))
                    .filter(refreshToken -> !refreshToken.isRevoked())
                    .toList();
        }
    }
}
