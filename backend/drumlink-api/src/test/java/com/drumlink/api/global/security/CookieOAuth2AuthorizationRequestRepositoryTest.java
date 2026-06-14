package com.drumlink.api.global.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.Cookie;

class CookieOAuth2AuthorizationRequestRepositoryTest {

    private CookieOAuth2AuthorizationRequestRepository repository;

    @BeforeEach
    void setUp() {
        JwtProperties jwtProperties = new JwtProperties();
        jwtProperties.setSecret("test-secret-that-is-long-enough-for-hmac");
        jwtProperties.setCookieSecure(false);
        jwtProperties.setCookieDomain("");

        repository = new CookieOAuth2AuthorizationRequestRepository(jwtProperties, new ObjectMapper());
    }

    @Test
    void saveAndLoadAuthorizationRequestFromSignedCookie() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        OAuth2AuthorizationRequest authorizationRequest = authorizationRequest();

        repository.saveAuthorizationRequest(authorizationRequest, new MockHttpServletRequest(), response);

        MockHttpServletRequest callbackRequest = new MockHttpServletRequest();
        callbackRequest.setCookies(response.getCookie("DRUMLINK_OAUTH2_AUTHORIZATION_REQUEST"));

        OAuth2AuthorizationRequest loaded = repository.loadAuthorizationRequest(callbackRequest);

        assertThat(loaded.getClientId()).isEqualTo("kakao-client-id");
        assertThat(loaded.getRedirectUri()).isEqualTo("http://localhost:8080/login/oauth2/code/kakao");
        assertThat(loaded.getScopes()).containsExactly("account_email");
        assertThat(loaded.getState()).isEqualTo("state-value");
        assertThat((String) loaded.getAttribute(OAuth2ParameterNames.REGISTRATION_ID)).isEqualTo("kakao");
    }

    @Test
    void tamperedCookieIsRejected() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        repository.saveAuthorizationRequest(authorizationRequest(), new MockHttpServletRequest(), response);

        Cookie cookie = response.getCookie("DRUMLINK_OAUTH2_AUTHORIZATION_REQUEST");
        cookie.setValue(cookie.getValue() + "tampered");

        MockHttpServletRequest callbackRequest = new MockHttpServletRequest();
        callbackRequest.setCookies(cookie);

        assertThat(repository.loadAuthorizationRequest(callbackRequest)).isNull();
    }

    @Test
    void removeAuthorizationRequestExpiresCookie() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        repository.saveAuthorizationRequest(authorizationRequest(), new MockHttpServletRequest(), response);

        MockHttpServletRequest callbackRequest = new MockHttpServletRequest();
        callbackRequest.setCookies(response.getCookie("DRUMLINK_OAUTH2_AUTHORIZATION_REQUEST"));

        MockHttpServletResponse callbackResponse = new MockHttpServletResponse();
        OAuth2AuthorizationRequest removed = repository.removeAuthorizationRequest(callbackRequest, callbackResponse);

        assertThat(removed).isNotNull();
        assertThat(callbackResponse.getCookie("DRUMLINK_OAUTH2_AUTHORIZATION_REQUEST").getMaxAge()).isZero();
    }

    private OAuth2AuthorizationRequest authorizationRequest() {
        return OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri("https://kauth.kakao.com/oauth/authorize")
                .clientId("kakao-client-id")
                .redirectUri("http://localhost:8080/login/oauth2/code/kakao")
                .scopes(Set.of("account_email"))
                .state("state-value")
                .additionalParameters(Map.of("prompt", "login"))
                .attributes(Map.of(OAuth2ParameterNames.REGISTRATION_ID, "kakao"))
                .authorizationRequestUri("https://kauth.kakao.com/oauth/authorize?state=state-value")
                .build();
    }
}
