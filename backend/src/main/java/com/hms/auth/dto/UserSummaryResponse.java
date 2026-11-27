package com.hms.auth.dto;

import com.hms.auth.domain.UserStatus;

import java.time.Instant;
import java.util.List;

public record UserSummaryResponse(
        String publicId,
        String username,
        String fullName,
        String emailMasked,
        String phoneMasked,
        UserStatus status,
        boolean mfaEnabled,
        String preferredLocale,
        Instant lastLoginAt,
        List<AuthResponse.BranchAccessDto> branches
) {
}
