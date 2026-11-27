package com.hms.auth.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "hms.security.jwt")
public class JwtProperties {
    private String issuer = "https://api.hms.in";
    private long accessTokenTtlSeconds = 900;
    private long refreshTokenTtlSeconds = 604800;
    private long mfaChallengeTtlSeconds = 300;
    private boolean cookieSecure = false;
    private String privateKeyPem;
    private String publicKeyPem;
}
