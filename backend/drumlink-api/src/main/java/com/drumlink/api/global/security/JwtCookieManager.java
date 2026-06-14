package com.drumlink.api.global.security;

import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtCookieManager {

    private final JwtProperties jwtProperties;

    public JwtCookieManager(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    public void addTokenCookies(HttpServletResponse response, String accessToken, String refreshToken) {
        addCookie(response, jwtProperties.getAccessCookieName(), accessToken,
                Duration.ofSeconds(jwtProperties.getAccessTokenExpirationSeconds()));
        addCookie(response, jwtProperties.getRefreshCookieName(), refreshToken,
                Duration.ofSeconds(jwtProperties.getRefreshTokenExpirationSeconds()));
    }

    public void clearTokenCookies(HttpServletResponse response) {
        addCookie(response, jwtProperties.getAccessCookieName(), "", Duration.ZERO);
        addCookie(response, jwtProperties.getRefreshCookieName(), "", Duration.ZERO);
    }

    public void clearLegacySessionCookie(HttpServletResponse response) {
        addCookie(response, "JSESSIONID", "", Duration.ZERO);
    }

    public Optional<String> resolveRefreshToken(HttpServletRequest request) {
        return resolveCookie(request, jwtProperties.getRefreshCookieName());
    }

    private Optional<String> resolveCookie(HttpServletRequest request, String cookieName) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }

        return Arrays.stream(cookies)
                .filter(cookie -> cookieName.equals(cookie.getName()))
                .map(Cookie::getValue)
                .findFirst();
    }

    private void addCookie(HttpServletResponse response, String name, String value, Duration maxAge) {
        ResponseCookie.ResponseCookieBuilder builder = ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(jwtProperties.isCookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge);

        if (StringUtils.hasText(jwtProperties.getCookieDomain())) {
            builder.domain(jwtProperties.getCookieDomain());
        }

        response.addHeader(HttpHeaders.SET_COOKIE, builder.build().toString());
    }
}
