package com.auth.library.application.usecase;

import com.auth.library.domain.model.AuthUser;
import com.auth.library.domain.port.in.TokenValidationUseCase;
import com.auth.library.domain.port.out.TokenGeneratorPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TokenValidationService implements TokenValidationUseCase {

    private final TokenGeneratorPort tokenGenerator;

    @Override
    public boolean validateToken(String token) {
        return tokenGenerator.validateToken(token);
    }

    @Override
    public AuthUser extractUserFromToken(String token) {
        return tokenGenerator.extractUser(token);
    }
}
