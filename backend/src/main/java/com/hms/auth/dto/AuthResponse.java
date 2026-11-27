package com.hms.auth.dto;

import java.util.List;
import java.util.Set;

public record AuthResponse(
        String status,
        String accessToken,
        long expiresInSeconds,
        String challengeToken,
        String mfaMethod,
        UserProfileDto user
) {
    public record BranchAccessDto(
            String branchPublicId,
            String branchCode,
            String branchName,
            boolean defaultBranch,
            Set<String> roles
    ) {
    }

    public record UserProfileDto(
            String publicId,
            String orgPublicId,
            String orgCode,
            String orgName,
            String username,
            String fullName,
            String preferredLocale,
            boolean mfaEnabled,
            Set<String> permissions,
            List<BranchAccessDto> branches
    ) {
    }

    public static AuthResponse mfaChallenge(String challengeToken, long expiresInSeconds) {
        return new AuthResponse("MFA_REQUIRED", null, expiresInSeconds, challengeToken, "TOTP", null);
    }

    public static AuthResponse authenticated(String accessToken, long expiresInSeconds, UserProfileDto user) {
        return new AuthResponse("AUTHENTICATED", accessToken, expiresInSeconds, null, null, user);
    }
}
