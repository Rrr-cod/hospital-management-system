package com.hms.auth.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    @Test
    void shouldIssueAndValidateRs256AccessToken() {
        JwtProperties props = new JwtProperties();
        JwtService jwtService = new JwtService(props, new MockEnvironment());
        jwtService.initKeys();

        UUID publicId = UUID.randomUUID();
        String token = jwtService.issueAccessToken(
                42L,
                publicId,
                7L,
                100L,
                Map.of("br-uuid-1", 100L),
                Set.of("DOCTOR"),
                Set.of("PATIENT_READ", "EMR_READ"),
                "mr"
        );

        Claims claims = jwtService.parseAndValidate(token);
        assertThat(claims.getSubject()).isEqualTo(publicId.toString());
        assertThat(claims.get("orgId", Number.class).longValue()).isEqualTo(7L);
        assertThat(jwtService.extractStringSet(claims, "perms")).containsExactlyInAnyOrder("PATIENT_READ", "EMR_READ");
        assertThat(jwtService.extractBranchMap(claims)).containsEntry("br-uuid-1", 100L);
    }
}
