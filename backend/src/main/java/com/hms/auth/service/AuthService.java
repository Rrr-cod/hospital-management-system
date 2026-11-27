package com.hms.auth.service;

import com.hms.auth.domain.Permission;
import com.hms.auth.domain.RefreshToken;
import com.hms.auth.domain.User;
import com.hms.auth.domain.UserBranchRole;
import com.hms.auth.domain.UserStatus;
import com.hms.auth.dto.AuthResponse;
import com.hms.auth.dto.LoginRequest;
import com.hms.auth.dto.MfaSetupResponse;
import com.hms.auth.dto.VerifyMfaRequest;
import com.hms.auth.repository.RefreshTokenRepository;
import com.hms.auth.repository.UserBranchRoleRepository;
import com.hms.auth.repository.UserRepository;
import com.hms.auth.security.JwtProperties;
import com.hms.auth.security.JwtService;
import com.hms.auth.security.RateLimiterService;
import com.hms.auth.security.TotpService;
import com.hms.shared.audit.PhiAction;
import com.hms.shared.audit.PhiAuditService;
import com.hms.shared.context.TenantContext;
import com.hms.shared.crypto.FieldEncryptionService;
import com.hms.shared.exception.BusinessRuleException;
import com.hms.shared.exception.ResourceNotFoundException;
import com.hms.shared.exception.UnauthorizedException;
import com.hms.tenant.domain.Branch;
import com.hms.tenant.domain.Organization;
import com.hms.tenant.repository.OrganizationRepository;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration LOCKOUT_DURATION = Duration.ofMinutes(15);
    private static final String MFA_AAD = "users.mfa_secret";

    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final UserBranchRoleRepository userBranchRoleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final TotpService totpService;
    private final FieldEncryptionService encryptionService;
    private final RateLimiterService rateLimiterService;
    private final PhiAuditService auditService;

    private final SecureRandom secureRandom = new SecureRandom();

    public record IssuedSession(AuthResponse response, String rawRefreshToken) {
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public IssuedSession login(LoginRequest request, String ipAddress, String userAgent) {
        rateLimiterService.checkLimit("login:" + ipAddress + ":" + request.orgCode().toLowerCase(), 15, Duration.ofMinutes(1));

        Organization org = organizationRepository.findByCodeIgnoreCaseAndDeletedAtIsNull(request.orgCode().trim())
                .filter(o -> o.getStatus() == Organization.OrgStatus.ACTIVE || o.getStatus() == Organization.OrgStatus.TRIAL)
                .orElseThrow(() -> new UnauthorizedException("INVALID_CREDENTIALS", "error.invalid_credentials", "Invalid credentials"));

        User user = userRepository.findByOrgIdAndUsernameIgnoreCaseAndDeletedAtIsNull(org.getId(), request.username().trim())
                .orElseThrow(() -> {
                    auditService.logEvent(org.getId(), null, null, null, null, PhiAction.LOGIN_FAILED,
                            "USER", request.username(), Map.of("reason", "USER_NOT_FOUND"));
                    return new UnauthorizedException("INVALID_CREDENTIALS", "error.invalid_credentials", "Invalid credentials");
                });

        Instant now = Instant.now();
        if (user.getStatus() == UserStatus.DISABLED || user.getStatus() == UserStatus.LOCKED) {
            throw new UnauthorizedException("ACCOUNT_LOCKED", "error.account_locked", "Account is locked or disabled");
        }
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            throw new UnauthorizedException("ACCOUNT_LOCKED", "error.account_locked", "Account is temporarily locked");
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts((byte) Math.min(attempts, 100));
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                user.setLockedUntil(now.plus(LOCKOUT_DURATION));
            }
            userRepository.save(user);
            auditService.logEvent(org.getId(), null, user.getId(), null, null, PhiAction.LOGIN_FAILED,
                    "USER", user.getPublicId(), Map.of("attempts", attempts));
            throw new UnauthorizedException("INVALID_CREDENTIALS", "error.invalid_credentials", "Invalid credentials");
        }

        user.setFailedLoginAttempts((byte) 0);
        user.setLockedUntil(null);

        if (user.isMfaEnabled()) {
            userRepository.save(user);
            String challenge = jwtService.issueMfaChallengeToken(
                    user.getId(), UUID.fromString(user.getPublicId()), org.getId());
            return new IssuedSession(AuthResponse.mfaChallenge(challenge, jwtProperties.getMfaChallengeTtlSeconds()), null);
        }

        return issueTokensForUser(org, user, ipAddress, userAgent, UUID.randomUUID().toString());
    }

    @Transactional
    public IssuedSession verifyMfa(VerifyMfaRequest request, String ipAddress, String userAgent) {
        Claims claims;
        try {
            claims = jwtService.parseAndValidate(request.challengeToken());
        } catch (Exception ex) {
            throw new UnauthorizedException("INVALID_MFA_CHALLENGE", "error.invalid_mfa", "Invalid or expired MFA challenge");
        }
        if (!"MFA_CHALLENGE".equals(claims.get("typ", String.class))) {
            throw new UnauthorizedException("INVALID_MFA_CHALLENGE", "error.invalid_mfa", "Invalid token type");
        }

        Long orgId = claims.get("orgId", Number.class).longValue();
        String userPublicId = claims.getSubject();

        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new UnauthorizedException("INVALID_MFA_CHALLENGE", "error.invalid_mfa", "Organization not found"));
        User user = userRepository.findByOrgIdAndPublicIdAndDeletedAtIsNull(orgId, userPublicId)
                .orElseThrow(() -> new UnauthorizedException("INVALID_MFA_CHALLENGE", "error.invalid_mfa", "User not found"));

        String secret = encryptionService.decrypt(user.getMfaSecretEnc(), orgId, MFA_AAD);
        if (!totpService.verifyCode(secret, request.code())) {
            auditService.logEvent(orgId, null, user.getId(), null, null, PhiAction.LOGIN_FAILED,
                    "USER", user.getPublicId(), Map.of("reason", "INVALID_TOTP"));
            throw new UnauthorizedException("INVALID_MFA_CODE", "error.invalid_mfa", "Invalid verification code");
        }

        return issueTokensForUser(org, user, ipAddress, userAgent, UUID.randomUUID().toString());
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public IssuedSession refreshSession(String rawRefreshToken, String ipAddress, String userAgent) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("MISSING_REFRESH_TOKEN", "error.unauthorized", "Missing refresh token");
        }

        String hash = sha256Hex(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHashForUpdate(hash)
                .orElseThrow(() -> new UnauthorizedException("INVALID_REFRESH_TOKEN", "error.unauthorized", "Invalid refresh token"));

        Instant now = Instant.now();
        if (existing.isRevoked()) {
            // Replay attack detected: revoke the entire token family immediately
            refreshTokenRepository.revokeFamily(existing.getFamilyId(), now);
            auditService.logEvent(existing.getOrgId(), null, existing.getUserId(), null, null,
                    PhiAction.SECURITY_ALERT, "REFRESH_TOKEN", existing.getFamilyId(),
                    Map.of("reason", "REFRESH_TOKEN_REUSE_DETECTED"));
            throw new UnauthorizedException("TOKEN_REUSE_DETECTED", "error.token_reuse", "Session invalidated due to token reuse");
        }

        if (existing.isExpired()) {
            throw new UnauthorizedException("REFRESH_TOKEN_EXPIRED", "error.unauthorized", "Refresh token expired");
        }

        existing.setRevokedAt(now);
        refreshTokenRepository.save(existing);

        Organization org = organizationRepository.findById(existing.getOrgId())
                .orElseThrow(() -> new UnauthorizedException("INVALID_ORG", "error.unauthorized", "Organization inactive"));
        User user = userRepository.findById(existing.getUserId())
                .filter(u -> u.getDeletedAt() == null && u.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new UnauthorizedException("INVALID_USER", "error.unauthorized", "User inactive"));

        return issueTokensForUser(org, user, ipAddress, userAgent, existing.getFamilyId());
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(sha256Hex(rawRefreshToken)).ifPresent(token -> {
            refreshTokenRepository.revokeFamily(token.getFamilyId(), Instant.now());
        });
    }

    @Transactional
    public MfaSetupResponse initiateTotpSetup() {
        Long orgId = TenantContext.requireOrgId();
        Long userId = TenantContext.requireUserId();

        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("ORG_NOT_FOUND", "Organization not found"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));

        String secret = totpService.generateSecret();
        user.setMfaSecretEnc(encryptionService.encrypt(secret, orgId, MFA_AAD));
        userRepository.save(user);

        String qr = totpService.buildQrDataUri(org.getCode(), user.getUsername(), secret);
        return new MfaSetupResponse(secret, qr);
    }

    @Transactional
    public void confirmTotpSetup(String code) {
        Long orgId = TenantContext.requireOrgId();
        Long userId = TenantContext.requireUserId();

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));

        String secret = encryptionService.decrypt(user.getMfaSecretEnc(), orgId, MFA_AAD);
        if (secret == null || !totpService.verifyCode(secret, code)) {
            throw new BusinessRuleException("INVALID_TOTP", "error.invalid_mfa", "Invalid TOTP verification code");
        }
        user.setMfaEnabled(true);
        userRepository.save(user);
    }

    private IssuedSession issueTokensForUser(
            Organization org,
            User user,
            String ipAddress,
            String userAgent,
            String familyId
    ) {
        List<UserBranchRole> assignments = userBranchRoleRepository
                .findActiveAssignmentsWithPermissions(org.getId(), user.getId());
        if (assignments.isEmpty()) {
            throw new UnauthorizedException("NO_BRANCH_ACCESS", "error.forbidden", "User has no active branch role");
        }

        Map<Long, Branch> branchEntities = new LinkedHashMap<>();
        Map<Long, Set<String>> branchRoles = new LinkedHashMap<>();
        Map<String, Long> branchMap = new HashMap<>();
        Set<String> allRoles = new HashSet<>();
        Set<String> allPermissions = new HashSet<>();
        Long defaultBranchId = null;

        for (UserBranchRole ubr : assignments) {
            Branch branch = ubr.getBranch();
            branchEntities.putIfAbsent(branch.getId(), branch);
            branchMap.putIfAbsent(branch.getPublicId(), branch.getId());
            branchRoles.computeIfAbsent(branch.getId(), k -> new HashSet<>()).add(ubr.getRole().getCode());
            allRoles.add(ubr.getRole().getCode());
            for (Permission p : ubr.getRole().getPermissions()) {
                allPermissions.add(p.getCode());
            }
            if (ubr.isDefaultBranch() || defaultBranchId == null) {
                defaultBranchId = branch.getId();
            }
        }

        Long finalDefaultBranchId = defaultBranchId;
        List<AuthResponse.BranchAccessDto> branchDtos = new ArrayList<>();
        for (Map.Entry<Long, Branch> entry : branchEntities.entrySet()) {
            Branch b = entry.getValue();
            branchDtos.add(new AuthResponse.BranchAccessDto(
                    b.getPublicId(),
                    b.getCode(),
                    b.getName(),
                    b.getId().equals(finalDefaultBranchId),
                    branchRoles.get(b.getId())
            ));
        }

        String accessToken = jwtService.issueAccessToken(
                user.getId(),
                UUID.fromString(user.getPublicId()),
                org.getId(),
                finalDefaultBranchId,
                branchMap,
                allRoles,
                allPermissions,
                user.getPreferredLocale()
        );

        String rawRefresh = generateOpaqueToken();
        RefreshToken refreshToken = RefreshToken.builder()
                .orgId(org.getId())
                .userId(user.getId())
                .tokenHash(sha256Hex(rawRefresh))
                .familyId(familyId)
                .ipAddress(ipAddress)
                .deviceInfo(userAgent != null && userAgent.length() > 255 ? userAgent.substring(0, 255) : userAgent)
                .expiresAt(Instant.now().plusSeconds(jwtProperties.getRefreshTokenTtlSeconds()))
                .build();
        refreshTokenRepository.save(refreshToken);

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        auditService.logEvent(org.getId(), finalDefaultBranchId, user.getId(),
                String.join(",", allRoles), null, PhiAction.LOGIN_SUCCESS, "USER", user.getPublicId(), null);

        AuthResponse.UserProfileDto profile = new AuthResponse.UserProfileDto(
                user.getPublicId(),
                org.getPublicId(),
                org.getCode(),
                org.getName(),
                user.getUsername(),
                user.getFullName(),
                user.getPreferredLocale(),
                user.isMfaEnabled(),
                allPermissions,
                branchDtos
        );

        return new IssuedSession(
                AuthResponse.authenticated(accessToken, jwtProperties.getAccessTokenTtlSeconds(), profile),
                rawRefresh
        );
    }

    private String generateOpaqueToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
