# Esempio di Utilizzo della Libreria

## Progetto Consumer

### 1. Struttura del progetto consumer

```
my-app/
├── pom.xml
└── src/main/java/com/myapp/
    ├── MyApplication.java
    ├── controller/
    │   └── AuthController.java
    ├── repository/
    │   └── UserDatabaseRepository.java
    └── entity/
        └── UserEntity.java
```

### 2. pom.xml del progetto consumer

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.2.0</version>
    </parent>

    <groupId>com.myapp</groupId>
    <artifactId>my-application</artifactId>
    <version>1.0.0</version>

    <dependencies>
        <!-- Aggiungi la libreria di autenticazione -->
        <dependency>
            <groupId>com.auth.library</groupId>
            <artifactId>spring-auth-hexagonal</artifactId>
            <version>1.0.0</version>
        </dependency>

        <!-- Altre dipendenze -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>

        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>postgresql</artifactId>
        </dependency>
    </dependencies>
</project>
```

### 3. application.yml

```yaml
spring:
  application:
    name: my-application
  datasource:
    url: jdbc:postgresql://localhost:5432/mydb
    username: user
    password: password
  jpa:
    hibernate:
      ddl-auto: update

# Configurazione libreria auth
auth:
  jwt:
    enabled: true
    secret: "myCustomSecretKeyThatIsAtLeast256BitsLongForSecurity"
    expiration: 7200000  # 2 ore
    refresh-expiration: 604800000  # 7 giorni

  basic-auth:
    enabled: false

  oauth2:
    enabled: false

  public-endpoints:
    - /api/auth/login
    - /api/auth/register
    - /actuator/**
    - /swagger-ui/**
```

### 4. Implementazione Repository

```java
package com.myapp.repository;

import com.auth.library.domain.model.AuthUser;
import com.auth.library.domain.port.out.UserRepositoryPort;
import com.myapp.entity.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class UserDatabaseRepository implements UserRepositoryPort {

    private final UserJpaRepository jpaRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public Optional<AuthUser> findByUsername(String username) {
        return jpaRepository.findByUsername(username)
                .map(this::toAuthUser);
    }

    @Override
    public Optional<AuthUser> findByEmail(String email) {
        return jpaRepository.findByEmail(email)
                .map(this::toAuthUser);
    }

    @Override
    public AuthUser save(AuthUser user) {
        UserEntity entity = toEntity(user);
        UserEntity saved = jpaRepository.save(entity);
        return toAuthUser(saved);
    }

    private AuthUser toAuthUser(UserEntity entity) {
        return AuthUser.builder()
                .username(entity.getUsername())
                .password(entity.getPassword())
                .email(entity.getEmail())
                .roles(entity.getRoles())
                .enabled(entity.isEnabled())
                .accountNonExpired(true)
                .accountNonLocked(true)
                .credentialsNonExpired(true)
                .build();
    }

    private UserEntity toEntity(AuthUser user) {
        UserEntity entity = new UserEntity();
        entity.setUsername(user.getUsername());
        entity.setPassword(
            user.getPassword().startsWith("$2a$")
                ? user.getPassword()
                : passwordEncoder.encode(user.getPassword())
        );
        entity.setEmail(user.getEmail());
        entity.setRoles(user.getRoles());
        entity.setEnabled(user.isEnabled());
        return entity;
    }
}
```

### 5. Controller di Autenticazione

```java
package com.myapp.controller;

import com.auth.library.domain.model.AuthRequest;
import com.auth.library.domain.model.AuthToken;
import com.auth.library.domain.model.AuthUser;
import com.auth.library.domain.port.in.AuthenticationUseCase;
import com.auth.library.domain.port.out.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationUseCase authenticationUseCase;
    private final UserRepositoryPort userRepository;

    @PostMapping("/register")
    public ResponseEntity<String> register(@RequestBody AuthRequest request) {
        AuthUser user = AuthUser.builder()
                .username(request.getUsername())
                .password(request.getPassword())
                .email(request.getEmail())
                .roles(Set.of("ROLE_USER"))
                .enabled(true)
                .accountNonExpired(true)
                .accountNonLocked(true)
                .credentialsNonExpired(true)
                .build();

        userRepository.save(user);
        return ResponseEntity.ok("User registered successfully");
    }

    @PostMapping("/login")
    public ResponseEntity<AuthToken> login(@RequestBody AuthRequest request) {
        AuthToken token = authenticationUseCase.authenticate(request);
        return ResponseEntity.ok(token);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthToken> refresh(@RequestBody RefreshTokenRequest request) {
        AuthToken token = authenticationUseCase.refreshToken(request.getRefreshToken());
        return ResponseEntity.ok(token);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.substring(7);
        authenticationUseCase.logout(token);
        return ResponseEntity.ok().build();
    }
}

class RefreshTokenRequest {
    private String refreshToken;

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
```

### 6. Controller Protetto

```java
package com.myapp.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/secure")
@RequiredArgsConstructor
public class SecureController {

    @GetMapping("/user")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<String> getUserData(Authentication authentication) {
        return ResponseEntity.ok("Hello " + authentication.getName());
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> getAdminData() {
        return ResponseEntity.ok("Admin data");
    }

    @GetMapping("/public")
    public ResponseEntity<String> getPublicData() {
        return ResponseEntity.ok("Public data");
    }
}
```

## Test con cURL

### 1. Registra un utente

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john",
    "password": "password123",
    "email": "john@example.com"
  }'
```

### 2. Login

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john",
    "password": "password123"
  }'
```

Risposta:
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer",
  "expiresAt": "2024-01-01T12:00:00Z",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

### 3. Accedi a risorsa protetta

```bash
curl -X GET http://localhost:8080/api/secure/user \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
```

### 4. Refresh token

```bash
curl -X POST http://localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{
    "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
  }'
```

## Personalizzazioni Avanzate

### Aggiungere campi custom all'AuthUser

```java
@Component
@Primary
public class CustomTokenGenerator extends JwtTokenGenerator {

    @Override
    public AuthToken generateToken(AuthUser user) {
        // Aggiungi claim personalizzati
        Map<String, Object> customClaims = new HashMap<>();
        customClaims.put("department", "IT");
        customClaims.put("permissions", List.of("READ", "WRITE"));

        return super.generateToken(user);
    }
}
```

### Configurare OAuth2

```yaml
auth:
  oauth2:
    enabled: true
    client-id: your-google-client-id
    client-secret: your-google-client-secret
    redirect-uri: http://localhost:8080/login/oauth2/code/google
    authorization-uri: https://accounts.google.com/o/oauth2/v2/auth
    token-uri: https://oauth2.googleapis.com/token
    user-info-uri: https://www.googleapis.com/oauth2/v3/userinfo
```

### Abilitare Basic Auth

```yaml
auth:
  basic-auth:
    enabled: true
```

Utilizzo:
```bash
curl -X GET http://localhost:8080/api/secure/user \
  -u john:password123
```
