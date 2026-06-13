package com.drumlink.api.global.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.frontend")
public class FrontendProperties {

    private String authSuccessUrl;
    private String authFailureUrl;

    public String getAuthSuccessUrl() {
        return authSuccessUrl;
    }

    public void setAuthSuccessUrl(String authSuccessUrl) {
        this.authSuccessUrl = authSuccessUrl;
    }

    public String getAuthFailureUrl() {
        return authFailureUrl;
    }

    public void setAuthFailureUrl(String authFailureUrl) {
        this.authFailureUrl = authFailureUrl;
    }
}
