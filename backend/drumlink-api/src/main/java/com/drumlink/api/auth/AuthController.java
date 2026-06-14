package com.drumlink.api.auth;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drumlink.api.auth.dto.AuthMeResponse;
import com.drumlink.api.global.security.CurrentUserPrincipal;
import com.drumlink.api.global.security.JwtCookieManager;
import com.drumlink.common.response.ApiResponse;

import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JwtCookieManager jwtCookieManager;

    public AuthController(JwtCookieManager jwtCookieManager) {
        this.jwtCookieManager = jwtCookieManager;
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

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletResponse response) {
        jwtCookieManager.clearTokenCookies(response);
        jwtCookieManager.clearLegacySessionCookie(response);
        SecurityContextHolder.clearContext();
        return ApiResponse.empty();
    }
}
