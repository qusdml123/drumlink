package com.drumlink.domain.user;

import java.util.Optional;

public interface UserRepository {

    User save(User user);

    Optional<User> findById(Long id);

    Optional<User> findByProviderAndProviderId(OAuthProvider provider, String providerId);
}
