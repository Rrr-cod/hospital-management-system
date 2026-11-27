package com.hms.auth.dto;

public record MfaSetupResponse(
        String secret,
        String qrCodeDataUri
) {
}
