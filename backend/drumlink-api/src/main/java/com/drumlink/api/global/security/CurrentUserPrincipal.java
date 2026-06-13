package com.drumlink.api.global.security;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.core.user.OAuth2User;

import com.drumlink.domain.user.OAuthProvider;
import com.drumlink.domain.user.User;
import com.drumlink.domain.user.UserRole;

public class CurrentUserPrincipal implements UserDetails, OAuth2User {

    private final Long id;
    private final String email;
    private final OAuthProvider provider;
    private final String providerId;
    private final String nickname;
    private final UserRole role;
    private final Map<String, Object> attributes;

    public CurrentUserPrincipal(User user) {
        this(user, Map.of());
    }

    public CurrentUserPrincipal(User user, Map<String, Object> attributes) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.provider = user.getProvider();
        this.providerId = user.getProviderId();
        this.nickname = user.getNickname();
        this.role = user.getRole();
        this.attributes = attributes;
    }

    public Long id() {
        return id;
    }

    public String email() {
        return email;
    }

    public OAuthProvider provider() {
        return provider;
    }

    public String providerId() {
        return providerId;
    }

    public String nickname() {
        return nickname;
    }

    public UserRole role() {
        return role;
    }

    @Override
    public Map<String, Object> getAttributes() {
        return attributes;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getName() {
        return String.valueOf(id);
    }

    @Override
    public String getPassword() {
        return "";
    }

    @Override
    public String getUsername() {
        return String.valueOf(id);
    }
}
