package com.drumlink.api.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drumlink.api.auth.dto.AuthMeResponse;
import com.drumlink.api.global.security.CurrentUserPrincipal;
import com.drumlink.api.global.security.JwtCookieManager;
import com.drumlink.api.global.security.JwtTokenProvider;
import com.drumlink.common.exception.ErrorCode;
import com.drumlink.common.exception.ErrorResponse;
import com.drumlink.common.response.ApiResponse;
import com.drumlink.domain.user.User;
import com.drumlink.domain.user.UserRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JwtCookieManager jwtCookieManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;

    public AuthController(
            JwtCookieManager jwtCookieManager,
            JwtTokenProvider jwtTokenProvider,
            UserRepository userRepository
    ) {
        this.jwtCookieManager = jwtCookieManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.userRepository = userRepository;
    }

    @GetMapping("/me")
    public ApiResponse<AuthMeResponse> me(@AuthenticationPrincipal CurrentUserPrincipal principal) {
        AuthMeResponse response = new AuthMeResponse(
                principal.id(),
                principal.email(),
                principal.provider(),
                principal.providerId(),
                principal.nickname(),
                principal.role()
        );
        return ApiResponse.success(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<Void>> refresh(HttpServletRequest request, HttpServletResponse response) {
        User user = jwtCookieManager.resolveRefreshToken(request)
                .flatMap(jwtTokenProvider::validateRefreshToken)
                .flatMap(claims -> userRepository.findById(claims.userId()))
                .orElse(null);

        if (user == null) {
            jwtCookieManager.clearTokenCookies(response);
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.failure(ErrorResponse.of(ErrorCode.UNAUTHORIZED, "Invalid refresh token")));
        }

        String accessToken = jwtTokenProvider.createAccessToken(user);
        String refreshToken = jwtTokenProvider.createRefreshToken(user);
        jwtCookieManager.addTokenCookies(response, accessToken, refreshToken);
        return ResponseEntity.ok(ApiResponse.empty());
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletResponse response) {
        jwtCookieManager.clearTokenCookies(response);
        jwtCookieManager.clearLegacySessionCookie(response);
        SecurityContextHolder.clearContext();
        return ApiResponse.empty();
    }
}
