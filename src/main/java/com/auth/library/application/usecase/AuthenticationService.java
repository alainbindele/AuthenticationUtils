package com.auth.library.application.usecase;

import com.auth.library.domain.model.AuthRequest;
import com.auth.library.domain.model.AuthToken;
import com.auth.library.domain.model.AuthUser;
import com.auth.library.domain.port.in.AuthenticationUseCase;
import com.auth.library.domain.port.out.TokenGeneratorPort;
import com.auth.library.domain.port.out.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthenticationService implements AuthenticationUseCase {

    private final UserRepositoryPort userRepository;
    private final TokenGeneratorPort tokenGenerator;
    private final PasswordEncoder passwordEncoder;

    @Override
    public AuthToken authenticate(AuthRequest request) {
        AuthUser user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid credentials");
        }

        if (!user.isEnabled()) {
            throw new RuntimeException("User account is disabled");
        }

        return tokenGenerator.generateToken(user);
    }

    @Override
    public AuthToken refreshToken(String refreshToken) {
        return tokenGenerator.refreshToken(refreshToken);
    }

    @Override
    public void logout(String token) {
    }
}
