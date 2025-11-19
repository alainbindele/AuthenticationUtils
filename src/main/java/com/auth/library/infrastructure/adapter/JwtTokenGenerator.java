package com.auth.library.infrastructure.adapter;

import com.auth.library.domain.model.AuthToken;
import com.auth.library.domain.model.AuthUser;
import com.auth.library.domain.port.out.TokenGeneratorPort;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
public class JwtTokenGenerator implements TokenGeneratorPort {

    private final SecretKey secretKey;
    private final long jwtExpirationMs;
    private final long refreshTokenExpirationMs;

    public JwtTokenGenerator(
            @Value("${auth.jwt.secret:defaultSecretKeyThatShouldBeAtLeast256BitsLongForHS256Algorithm}") String secret,
            @Value("${auth.jwt.expiration:3600000}") long jwtExpirationMs,
            @Value("${auth.jwt.refresh-expiration:86400000}") long refreshTokenExpirationMs) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.jwtExpirationMs = jwtExpirationMs;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
    }

    @Override
    public AuthToken generateToken(AuthUser user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusMillis(jwtExpirationMs);

        Map<String, Object> claims = new HashMap<>();
        claims.put("roles", user.getRoles());
        claims.put("email", user.getEmail());

        String token = Jwts.builder()
                .subject(user.getUsername())
                .claims(claims)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(secretKey)
                .compact();

        String refreshToken = generateRefreshToken(user.getUsername());

        return AuthToken.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresAt(expiresAt)
                .refreshToken(refreshToken)
                .build();
    }

    @Override
    public AuthToken refreshToken(String refreshToken) {
        if (!validateToken(refreshToken)) {
            throw new RuntimeException("Invalid refresh token");
        }

        String username = extractUsername(refreshToken);
        AuthUser user = AuthUser.builder()
                .username(username)
                .build();

        return generateToken(user);
    }

    @Override
    public boolean validateToken(String token) {
        try {
            Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (Exception e) {
            log.error("Token validation failed: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public AuthUser extractUser(String token) {
        Claims claims = extractAllClaims(token);

        return AuthUser.builder()
                .username(claims.getSubject())
                .email(claims.get("email", String.class))
                .build();
    }

    private String generateRefreshToken(String username) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusMillis(refreshTokenExpirationMs);

        return Jwts.builder()
                .subject(username)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(secretKey)
                .compact();
    }

    private String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
