package com.auth.library.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "auth")
public class AuthProperties {

    private JwtProperties jwt = new JwtProperties();
    private OAuth2Properties oauth2 = new OAuth2Properties();
    private BasicAuthProperties basicAuth = new BasicAuthProperties();
    private String[] publicEndpoints = new String[]{};

    @Data
    public static class JwtProperties {
        private boolean enabled = true;
        private String secret = "defaultSecretKeyThatShouldBeAtLeast256BitsLongForHS256Algorithm";
        private long expiration = 3600000;
        private long refreshExpiration = 86400000;
    }

    @Data
    public static class OAuth2Properties {
        private boolean enabled = false;
        private String clientId;
        private String clientSecret;
        private String redirectUri;
        private String authorizationUri;
        private String tokenUri;
        private String userInfoUri;
    }

    @Data
    public static class BasicAuthProperties {
        private boolean enabled = false;
    }
}
