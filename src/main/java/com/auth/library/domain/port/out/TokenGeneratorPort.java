package com.auth.library.domain.port.out;

import com.auth.library.domain.model.AuthToken;
import com.auth.library.domain.model.AuthUser;

public interface TokenGeneratorPort {
    AuthToken generateToken(AuthUser user);
    AuthToken refreshToken(String refreshToken);
    boolean validateToken(String token);
    AuthUser extractUser(String token);
}
