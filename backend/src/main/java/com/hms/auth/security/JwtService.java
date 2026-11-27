package com.hms.auth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;

import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtProperties properties;
    private final Environment environment;

    private PrivateKey privateKey;
    private PublicKey publicKey;

    @PostConstruct
    void initKeys() {
        boolean hasPem = properties.getPrivateKeyPem() != null && !properties.getPrivateKeyPem().isBlank()
                && properties.getPublicKeyPem() != null && !properties.getPublicKeyPem().isBlank();

        if (hasPem) {
            this.privateKey = parsePrivateKey(properties.getPrivateKeyPem());
            this.publicKey = parsePublicKey(properties.getPublicKeyPem());
            return;
        }

        if (environment.acceptsProfiles(Profiles.of("prod"))) {
            throw new IllegalStateException("HMS_JWT_PRIVATE_KEY_PEM and HMS_JWT_PUBLIC_KEY_PEM must be set in prod");
        }

        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair pair = generator.generateKeyPair();
            this.privateKey = pair.getPrivate();
            this.publicKey = pair.getPublic();
            log.warn("Generated ephemeral RSA-2048 JWT keypair for non-production profile.");
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to initialize RSA JWT keys", ex);
        }
    }

    public String issueAccessToken(
            Long userId,
            UUID userPublicId,
            Long orgId,
            Long defaultBranchId,
            Map<String, Long> branchPublicToInternalId,
            Set<String> roles,
            Set<String> permissions,
            String locale
    ) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(properties.getAccessTokenTtlSeconds());

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(properties.getIssuer())
                .subject(userPublicId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .claim("typ", "ACCESS")
                .claim("uid", userId)
                .claim("orgId", orgId)
                .claim("defaultBranchId", defaultBranchId)
                .claim("branchMap", branchPublicToInternalId)
                .claim("roles", roles)
                .claim("perms", permissions)
                .claim("locale", locale)
                .signWith(privateKey, Jwts.SIG.RS256)
                .compact();
    }

    public String issueMfaChallengeToken(Long userId, UUID userPublicId, Long orgId) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(properties.getMfaChallengeTtlSeconds());

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(properties.getIssuer())
                .subject(userPublicId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .claim("typ", "MFA_CHALLENGE")
                .claim("uid", userId)
                .claim("orgId", orgId)
                .signWith(privateKey, Jwts.SIG.RS256)
                .compact();
    }

    public Claims parseAndValidate(String token) {
        return Jwts.parser()
                .verifyWith(publicKey)
                .requireIssuer(properties.getIssuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    @SuppressWarnings("unchecked")
    public Set<String> extractStringSet(Claims claims, String claimName) {
        Object raw = claims.get(claimName);
        if (raw instanceof Collection<?> col) {
            return col.stream().map(Object::toString).collect(java.util.stream.Collectors.toSet());
        }
        return Set.of();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Long> extractBranchMap(Claims claims) {
        Object raw = claims.get("branchMap");
        if (raw instanceof Map<?, ?> map) {
            Map<String, Long> result = new java.util.HashMap<>();
            map.forEach((k, v) -> result.put(k.toString(), ((Number) v).longValue()));
            return result;
        }
        return Map.of();
    }

    private PrivateKey parsePrivateKey(String pem) {
        try {
            String clean = pem.replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", "")
                    .replaceAll("\\s", "");
            byte[] encoded = Base64.getDecoder().decode(clean);
            return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(encoded));
        } catch (Exception ex) {
            throw new IllegalStateException("Invalid RSA private key PEM", ex);
        }
    }

    private PublicKey parsePublicKey(String pem) {
        try {
            String clean = pem.replace("-----BEGIN PUBLIC KEY-----", "")
                    .replace("-----END PUBLIC KEY-----", "")
                    .replaceAll("\\s", "");
            byte[] encoded = Base64.getDecoder().decode(clean);
            return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(encoded));
        } catch (Exception ex) {
            throw new IllegalStateException("Invalid RSA public key PEM", ex);
        }
    }
}
