# Spring Auth Hexagonal Library

Libreria di autenticazione per Spring Boot con architettura esagonale (Hexagonal Architecture / Ports and Adapters).

## Caratteristiche

- **Architettura Esagonale**: Separazione completa tra dominio, applicazione e infrastruttura
- **JWT Authentication**: Generazione e validazione di token JWT
- **Basic Authentication**: Supporto per autenticazione HTTP Basic
- **OAuth2**: Predisposto per integrazione OAuth2
- **Auto-configurazione**: Integrazione automatica in progetti Spring Boot
- **Personalizzabile**: Facilmente estendibile e configurabile

## Struttura del Progetto

```
src/main/java/com/auth/library/
├── domain/                    # Layer Dominio (核心业务逻辑)
│   ├── model/                # Modelli di dominio
│   │   ├── AuthUser.java
│   │   ├── AuthToken.java
│   │   ├── AuthRequest.java
│   │   └── AuthenticationType.java
│   └── port/                 # Porte (interfacce)
│       ├── in/              # Porte in ingresso (use cases)
│       │   ├── AuthenticationUseCase.java
│       │   └── TokenValidationUseCase.java
│       └── out/             # Porte in uscita (repository, servizi esterni)
│           ├── TokenGeneratorPort.java
│           └── UserRepositoryPort.java
│
├── application/              # Layer Applicazione
│   └── usecase/             # Implementazione use cases
│       ├── AuthenticationService.java
│       └── TokenValidationService.java
│
└── infrastructure/           # Layer Infrastruttura
    ├── adapter/             # Adattatori
    │   ├── JwtTokenGenerator.java
    │   └── InMemoryUserRepository.java
    ├── config/              # Configurazione
    │   ├── AuthAutoConfiguration.java
    │   ├── AuthProperties.java
    │   └── SecurityConfig.java
    ├── filter/              # Filtri HTTP
    │   └── JwtAuthenticationFilter.java
    └── provider/            # Provider di autenticazione
        └── CustomUserDetailsService.java
```

## Installazione

### 1. Build della libreria

```bash
mvn clean install
```

### 2. Aggiungi la dipendenza al tuo progetto

```xml
<dependency>
    <groupId>com.auth.library</groupId>
    <artifactId>spring-auth-hexagonal</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Configurazione

### application.yml / application.properties

```yaml
auth:
  jwt:
    enabled: true
    secret: "yourSecretKeyThatShouldBeAtLeast256BitsLongForHS256Algorithm"
    expiration: 3600000      # 1 ora in millisecondi
    refresh-expiration: 86400000  # 24 ore in millisecondi

  basic-auth:
    enabled: false

  oauth2:
    enabled: false
    client-id: your-client-id
    client-secret: your-client-secret
    redirect-uri: http://localhost:8080/login/oauth2/code/provider
    authorization-uri: https://provider.com/oauth2/authorize
    token-uri: https://provider.com/oauth2/token
    user-info-uri: https://provider.com/userinfo

  public-endpoints:
    - /api/auth/login
    - /api/auth/register
    - /api/public/**
```

## Utilizzo

### 1. Implementa il UserRepositoryPort

La libreria fornisce un'implementazione in-memory di default. Per usare un database reale, implementa l'interfaccia:

```java
@Repository
public class DatabaseUserRepository implements UserRepositoryPort {

    @Autowired
    private UserJpaRepository jpaRepository;

    @Override
    public Optional<AuthUser> findByUsername(String username) {
        return jpaRepository.findByUsername(username)
            .map(this::mapToAuthUser);
    }

    @Override
    public Optional<AuthUser> findByEmail(String email) {
        return jpaRepository.findByEmail(email)
            .map(this::mapToAuthUser);
    }

    @Override
    public AuthUser save(AuthUser user) {
        UserEntity entity = mapToEntity(user);
        UserEntity saved = jpaRepository.save(entity);
        return mapToAuthUser(saved);
    }
}
```

### 2. Crea endpoint di autenticazione

```java
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationUseCase authenticationUseCase;

    @PostMapping("/login")
    public ResponseEntity<AuthToken> login(@RequestBody AuthRequest request) {
        AuthToken token = authenticationUseCase.authenticate(request);
        return ResponseEntity.ok(token);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthToken> refresh(@RequestParam String refreshToken) {
        AuthToken token = authenticationUseCase.refreshToken(refreshToken);
        return ResponseEntity.ok(token);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("Authorization") String token) {
        String jwt = token.substring(7);
        authenticationUseCase.logout(jwt);
        return ResponseEntity.ok().build();
    }
}
```

### 3. Proteggi le tue API

```java
@RestController
@RequestMapping("/api/protected")
public class ProtectedController {

    @GetMapping("/data")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<String> getProtectedData() {
        return ResponseEntity.ok("Dati protetti accessibili");
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> getAdminData() {
        return ResponseEntity.ok("Dati admin");
    }
}
```

## Architettura Esagonale

### Layer Dominio
Il dominio contiene la logica business pura, indipendente da framework e infrastruttura:
- **Model**: Entità di dominio (AuthUser, AuthToken)
- **Ports In**: Interfacce use case che definiscono cosa può fare l'applicazione
- **Ports Out**: Interfacce per servizi esterni (repository, token generator)

### Layer Applicazione
Implementa i casi d'uso orchestrando il dominio:
- **Use Cases**: Logica applicativa che usa le porte del dominio

### Layer Infrastruttura
Implementa i dettagli tecnici:
- **Adapters**: Implementazioni concrete delle porte out (JWT, Repository)
- **Filters**: Filtri HTTP per intercettare richieste
- **Config**: Configurazione Spring Security e auto-configuration

## Estensibilità

### Aggiungere un nuovo metodo di autenticazione

1. Crea un nuovo adapter che implementa `TokenGeneratorPort`
2. Registra il bean nella configurazione
3. Attiva/disattiva tramite properties

### Personalizzare la validazione del token

```java
@Component
@Primary
public class CustomTokenGenerator implements TokenGeneratorPort {
    // Implementazione personalizzata
}
```

## Vantaggi dell'Architettura Esagonale

1. **Testabilità**: Il dominio può essere testato senza dipendenze esterne
2. **Indipendenza**: Il business logic non dipende da framework
3. **Flessibilità**: Facile sostituire implementazioni (es. da in-memory a database)
4. **Manutenibilità**: Separazione chiara delle responsabilità
5. **Scalabilità**: Facile aggiungere nuove funzionalità

## Licenza

MIT License
