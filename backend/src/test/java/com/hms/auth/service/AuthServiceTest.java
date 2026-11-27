package com.hms.auth.service;

import com.hms.auth.domain.RefreshToken;
import com.hms.auth.domain.User;
import com.hms.auth.domain.UserStatus;
import com.hms.auth.dto.LoginRequest;
import com.hms.auth.repository.RefreshTokenRepository;
import com.hms.auth.repository.UserBranchRoleRepository;
import com.hms.auth.repository.UserRepository;
import com.hms.auth.security.JwtProperties;
import com.hms.auth.security.JwtService;
import com.hms.auth.security.RateLimiterService;
import com.hms.auth.security.TotpService;
import com.hms.shared.audit.PhiAction;
import com.hms.shared.audit.PhiAuditService;
import com.hms.shared.crypto.FieldEncryptionService;
import com.hms.shared.exception.UnauthorizedException;
import com.hms.tenant.domain.Organization;
import com.hms.tenant.repository.OrganizationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private OrganizationRepository organizationRepository;
    @Mock private UserRepository userRepository;
    @Mock private UserBranchRoleRepository userBranchRoleRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private JwtProperties jwtProperties;
    @Mock private TotpService totpService;
    @Mock private FieldEncryptionService encryptionService;
    @Mock private RateLimiterService rateLimiterService;
    @Mock private PhiAuditService auditService;

    @InjectMocks
    private AuthService authService;

    @Test
    void loginWithMfaEnabledShouldReturnChallengeWithoutIssuingRefreshToken() {
        Organization org = new Organization();
        org.setId(1L);
        org.setCode("SAHYADRI");
        org.setStatus(Organization.OrgStatus.ACTIVE);

        User user = new User();
        user.setId(10L);
        user.setOrgId(1L);
        user.setPublicId(UUID.randomUUID().toString());
        user.setUsername("dr.deshmukh");
        user.setPasswordHash("encoded");
        user.setStatus(UserStatus.ACTIVE);
        user.setMfaEnabled(true);

        when(organizationRepository.findByCodeIgnoreCaseAndDeletedAtIsNull("SAHYADRI")).thenReturn(Optional.of(org));
        when(userRepository.findByOrgIdAndUsernameIgnoreCaseAndDeletedAtIsNull(1L, "dr.deshmukh"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Password@123", "encoded")).thenReturn(true);
        when(jwtProperties.getMfaChallengeTtlSeconds()).thenReturn(300L);
        when(jwtService.issueMfaChallengeToken(eq(10L), any(UUID.class), eq(1L))).thenReturn("challenge-jwt");

        var session = authService.login(new LoginRequest("SAHYADRI", "dr.deshmukh", "Password@123"), "127.0.0.1", "JUnit");

        assertThat(session.response().status()).isEqualTo("MFA_REQUIRED");
        assertThat(session.response().challengeToken()).isEqualTo("challenge-jwt");
        assertThat(session.rawRefreshToken()).isNull();
    }

    @Test
    void refreshReuseShouldRevokeEntireTokenFamilyAndAuditAlert() {
        RefreshToken revoked = RefreshToken.builder()
                .orgId(1L)
                .userId(10L)
                .familyId("fam-123")
                .expiresAt(Instant.now().plusSeconds(3600))
                .revokedAt(Instant.now().minusSeconds(60))
                .build();

        when(refreshTokenRepository.findByTokenHashForUpdate(any())).thenReturn(Optional.of(revoked));

        assertThatThrownBy(() -> authService.refreshSession("replayed-secret", "127.0.0.1", "JUnit"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("reuse");

        verify(refreshTokenRepository).revokeFamily(eq("fam-123"), any(Instant.class));
        verify(auditService).logEvent(eq(1L), eq(null), eq(10L), eq(null), eq(null),
                eq(PhiAction.SECURITY_ALERT), eq("REFRESH_TOKEN"), eq("fam-123"), any());
    }
}
