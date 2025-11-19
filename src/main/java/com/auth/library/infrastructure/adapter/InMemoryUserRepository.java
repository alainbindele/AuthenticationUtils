package com.auth.library.infrastructure.adapter;

import com.auth.library.domain.model.AuthUser;
import com.auth.library.domain.port.out.UserRepositoryPort;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryUserRepository implements UserRepositoryPort {

    private final Map<String, AuthUser> usersByUsername = new ConcurrentHashMap<>();
    private final Map<String, AuthUser> usersByEmail = new ConcurrentHashMap<>();

    @Override
    public Optional<AuthUser> findByUsername(String username) {
        return Optional.ofNullable(usersByUsername.get(username));
    }

    @Override
    public Optional<AuthUser> findByEmail(String email) {
        return Optional.ofNullable(usersByEmail.get(email));
    }

    @Override
    public AuthUser save(AuthUser user) {
        usersByUsername.put(user.getUsername(), user);
        if (user.getEmail() != null) {
            usersByEmail.put(user.getEmail(), user);
        }
        return user;
    }
}
