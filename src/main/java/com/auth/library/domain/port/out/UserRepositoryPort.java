package com.auth.library.domain.port.out;

import com.auth.library.domain.model.AuthUser;

import java.util.Optional;

public interface UserRepositoryPort {
    Optional<AuthUser> findByUsername(String username);
    Optional<AuthUser> findByEmail(String email);
    AuthUser save(AuthUser user);
}
