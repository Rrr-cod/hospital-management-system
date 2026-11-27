package com.hms.portal.api;

import com.hms.billing.dto.BillingDtos;
import com.hms.clinical.dto.ClinicalDtos;
import com.hms.portal.service.PatientPortalService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/portal")
@RequiredArgsConstructor
public class PatientPortalController {

    private final PatientPortalService portalService;

    public record RequestOtpBody(
            @NotBlank String orgCode,
            @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$") String phone
    ) {}

    public record VerifyOtpBody(
            @NotBlank String orgCode,
            @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$") String phone,
            @NotBlank @Pattern(regexp = "^\\d{6}$") String otp
    ) {}

    @PostMapping("/auth/otp/request")
    public ResponseEntity<PatientPortalService.OtpRequestResponse> requestOtp(
            @Valid @RequestBody RequestOtpBody body, HttpServletRequest req) {
        return ResponseEntity.ok(portalService.requestLoginOtp(body.orgCode(), body.phone(), req.getRemoteAddr()));
    }

    @PostMapping("/auth/otp/verify")
    public ResponseEntity<PatientPortalService.PortalSessionResponse> verifyOtp(@Valid @RequestBody VerifyOtpBody body) {
        return ResponseEntity.ok(portalService.verifyLoginOtp(body.orgCode(), body.phone(), body.otp()));
    }

    @GetMapping("/profiles/{patientPublicId}/encounters")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<List<ClinicalDtos.EncounterDetailDto>> myEncounters(@PathVariable String patientPublicId) {
        return ResponseEntity.ok(portalService.getMyEncounters(patientPublicId));
    }

    @GetMapping("/profiles/{patientPublicId}/invoices")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<List<BillingDtos.InvoiceDto>> myInvoices(@PathVariable String patientPublicId) {
        return ResponseEntity.ok(portalService.getMyInvoices(patientPublicId));
    }
}
