package com.hms.auth.api;

import com.hms.auth.dto.AuthResponse;
import com.hms.auth.dto.LoginRequest;
import com.hms.auth.dto.MfaSetupResponse;
import com.hms.auth.dto.VerifyMfaRequest;
import com.hms.auth.security.JwtProperties;
import com.hms.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String REFRESH_COOKIE = "hms_refresh_token";

    private final AuthService authService;
    private final JwtProperties jwtProperties;

    public record ConfirmTotpRequest(
            @NotBlank @Pattern(regexp = "^\\d{6}$") String code
    ) {
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpReq) {
        var session = authService.login(request, extractIp(httpReq), httpReq.getHeader("User-Agent"));
        return buildAuthResponse(session);
    }

    @PostMapping("/2fa/verify")
    public ResponseEntity<AuthResponse> verifyMfa(@Valid @RequestBody VerifyMfaRequest request, HttpServletRequest httpReq) {
        var session = authService.verifyMfa(request, extractIp(httpReq), httpReq.getHeader("User-Agent"));
        return buildAuthResponse(session);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshCookie,
            HttpServletRequest httpReq
    ) {
        var session = authService.refreshSession(refreshCookie, extractIp(httpReq), httpReq.getHeader("User-Agent"));
        return buildAuthResponse(session);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = REFRESH_COOKIE, required = false) String refreshCookie) {
        authService.logout(refreshCookie);
        ResponseCookie clearCookie = ResponseCookie.from(REFRESH_COOKIE, "")
                .httpOnly(true)
                .secure(jwtProperties.isCookieSecure())
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(0)
                .build();
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, clearCookie.toString())
                .build();
    }

    @PostMapping("/2fa/setup")
    public ResponseEntity<MfaSetupResponse> setupTotp() {
        return ResponseEntity.ok(authService.initiateTotpSetup());
    }

    @PostMapping("/2fa/confirm")
    public ResponseEntity<Void> confirmTotp(@Valid @RequestBody ConfirmTotpRequest request) {
        authService.confirmTotpSetup(request.code());
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<AuthResponse> buildAuthResponse(AuthService.IssuedSession session) {
        var builder = ResponseEntity.ok();
        if (session.rawRefreshToken() != null) {
            ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE, session.rawRefreshToken())
                    .httpOnly(true)
                    .secure(jwtProperties.isCookieSecure())
                    .sameSite("Strict")
                    .path("/api/v1/auth")
                    .maxAge(jwtProperties.getRefreshTokenTtlSeconds())
                    .build();
            builder.header(HttpHeaders.SET_COOKIE, cookie.toString());
        }
        return builder.body(session.response());
    }

    private String extractIp(HttpServletRequest req) {
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }
}
