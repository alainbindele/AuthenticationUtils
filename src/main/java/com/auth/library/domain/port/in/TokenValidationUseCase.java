package com.auth.library.domain.port.in;

import com.auth.library.domain.model.AuthUser;

public interface TokenValidationUseCase {
    boolean validateToken(String token);
    AuthUser extractUserFromToken(String token);
}
