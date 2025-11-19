package com.auth.library.domain.port.in;

import com.auth.library.domain.model.AuthRequest;
import com.auth.library.domain.model.AuthToken;

public interface AuthenticationUseCase {
    AuthToken authenticate(AuthRequest request);
    AuthToken refreshToken(String refreshToken);
    void logout(String token);
}
