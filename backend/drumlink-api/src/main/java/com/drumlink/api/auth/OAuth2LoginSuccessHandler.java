package com.drumlink.api.auth;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.drumlink.api.global.security.CurrentUserPrincipal;
import com.drumlink.api.global.security.CookieOAuth2AuthorizationRequestRepository;
import com.drumlink.api.global.security.FrontendProperties;
import com.drumlink.api.global.security.JwtCookieManager;
import com.drumlink.domain.user.User;
import com.drumlink.domain.user.UserRepository;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final AuthTokenService authTokenService;
    private final JwtCookieManager jwtCookieManager;
    private final CookieOAuth2AuthorizationRequestRepository cookieOAuth2AuthorizationRequestRepository;
    private final FrontendProperties frontendProperties;

    public OAuth2LoginSuccessHandler(
            UserRepository userRepository,
            AuthTokenService authTokenService,
            JwtCookieManager jwtCookieManager,
            CookieOAuth2AuthorizationRequestRepository cookieOAuth2AuthorizationRequestRepository,
            FrontendProperties frontendProperties
    ) {
        this.userRepository = userRepository;
        this.authTokenService = authTokenService;
        this.jwtCookieManager = jwtCookieManager;
        this.cookieOAuth2AuthorizationRequestRepository = cookieOAuth2AuthorizationRequestRepository;
        this.frontendProperties = frontendProperties;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException, ServletException {
        CurrentUserPrincipal principal = (CurrentUserPrincipal) authentication.getPrincipal();
        User user = userRepository.findById(principal.id())
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found"));

        AuthTokenService.TokenPair tokenPair = authTokenService.issueTokens(user);
        jwtCookieManager.addTokenCookies(response, tokenPair.accessToken(), tokenPair.refreshToken());
        cookieOAuth2AuthorizationRequestRepository.expireAuthorizationRequestCookie(response);
        jwtCookieManager.clearLegacySessionCookie(response);
        response.sendRedirect(frontendProperties.getAuthSuccessUrl());
    }
}
