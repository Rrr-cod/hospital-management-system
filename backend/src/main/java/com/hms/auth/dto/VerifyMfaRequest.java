package com.hms.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerifyMfaRequest(
        @NotBlank(message = "Challenge token is required")
        String challengeToken,

        @NotBlank(message = "6-digit code is required")
        @Pattern(regexp = "^\\d{6}$", message = "TOTP code must be 6 digits")
        String code
) {
}
