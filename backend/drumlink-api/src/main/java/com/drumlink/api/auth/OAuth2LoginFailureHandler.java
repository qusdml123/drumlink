package com.drumlink.api.auth;

import java.io.IOException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import com.drumlink.api.global.security.CookieOAuth2AuthorizationRequestRepository;
import com.drumlink.api.global.security.FrontendProperties;
import com.drumlink.api.global.security.JwtCookieManager;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class OAuth2LoginFailureHandler implements AuthenticationFailureHandler {

    private final FrontendProperties frontendProperties;
    private final CookieOAuth2AuthorizationRequestRepository cookieOAuth2AuthorizationRequestRepository;
    private final JwtCookieManager jwtCookieManager;

    public OAuth2LoginFailureHandler(
            FrontendProperties frontendProperties,
            CookieOAuth2AuthorizationRequestRepository cookieOAuth2AuthorizationRequestRepository,
            JwtCookieManager jwtCookieManager
    ) {
        this.frontendProperties = frontendProperties;
        this.cookieOAuth2AuthorizationRequestRepository = cookieOAuth2AuthorizationRequestRepository;
        this.jwtCookieManager = jwtCookieManager;
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException, ServletException {
        cookieOAuth2AuthorizationRequestRepository.expireAuthorizationRequestCookie(response);
        jwtCookieManager.clearLegacySessionCookie(response);
        response.sendRedirect(frontendProperties.getAuthFailureUrl());
    }
}
