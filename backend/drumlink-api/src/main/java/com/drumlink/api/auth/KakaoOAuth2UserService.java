package com.drumlink.api.auth;

import java.util.Map;

import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.drumlink.api.global.security.CurrentUserPrincipal;
import com.drumlink.domain.user.OAuthProvider;
import com.drumlink.domain.user.User;
import com.drumlink.domain.user.UserRepository;

@Service
public class KakaoOAuth2UserService extends DefaultOAuth2UserService {

    private final UserRepository userRepository;

    public KakaoOAuth2UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oauth2User = super.loadUser(userRequest);
        Map<String, Object> attributes = oauth2User.getAttributes();

        String providerId = String.valueOf(attributes.get("id"));
        String email = extractEmail(attributes);
        String nickname = extractNickname(attributes);

        User user = userRepository.findByProviderAndProviderId(OAuthProvider.KAKAO, providerId)
                .map(existingUser -> {
                    existingUser.updateOAuthProfile(email, nickname);
                    return existingUser;
                })
                .orElseGet(() -> User.createKakaoUser(providerId, email, nickname));

        User savedUser = userRepository.save(user);
        return new CurrentUserPrincipal(savedUser, attributes);
    }

    private String extractEmail(Map<String, Object> attributes) {
        Object kakaoAccount = attributes.get("kakao_account");
        if (kakaoAccount instanceof Map<?, ?> account) {
            Object email = account.get("email");
            if (email != null) {
                return String.valueOf(email);
            }
        }
        return null;
    }

    private String extractNickname(Map<String, Object> attributes) {
        Object kakaoAccount = attributes.get("kakao_account");
        if (kakaoAccount instanceof Map<?, ?> account) {
            Object profile = account.get("profile");
            if (profile instanceof Map<?, ?> profileMap) {
                Object nickname = profileMap.get("nickname");
                if (nickname != null) {
                    return String.valueOf(nickname);
                }
            }
        }

        Object properties = attributes.get("properties");
        if (properties instanceof Map<?, ?> propertiesMap) {
            Object nickname = propertiesMap.get("nickname");
            if (nickname != null) {
                return String.valueOf(nickname);
            }
        }

        return "Kakao User";
    }
}
