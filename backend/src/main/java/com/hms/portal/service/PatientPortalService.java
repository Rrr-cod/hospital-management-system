package com.hms.portal.service;

import com.hms.auth.security.JwtProperties;
import com.hms.auth.security.JwtService;
import com.hms.auth.security.RateLimiterService;
import com.hms.billing.dto.BillingDtos;
import com.hms.billing.service.BillingService;
import com.hms.clinical.dto.ClinicalDtos;
import com.hms.clinical.service.ClinicalService;
import com.hms.patient.domain.Patient;
import com.hms.patient.repository.PatientRepository;
import com.hms.portal.domain.OtpVerification;
import com.hms.portal.repository.OtpVerificationRepository;
import com.hms.shared.audit.PhiAction;
import com.hms.shared.audit.PhiAuditService;
import com.hms.shared.context.TenantContext;
import com.hms.shared.crypto.BlindIndexService;
import com.hms.shared.exception.ResourceNotFoundException;
import com.hms.shared.exception.UnauthorizedException;
import com.hms.shared.outbox.OutboxPublisher;
import com.hms.tenant.domain.Branch;
import com.hms.tenant.domain.Organization;
import com.hms.tenant.repository.BranchRepository;
import com.hms.tenant.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PatientPortalService {

    private final OrganizationRepository orgRepository;
    private final BranchRepository branchRepository;
    private final PatientRepository patientRepository;
    private final OtpVerificationRepository otpRepository;
    private final BlindIndexService blindIndexService;
    private final RateLimiterService rateLimiterService;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final ClinicalService clinicalService;
    private final BillingService billingService;
    private final OutboxPublisher outboxPublisher;
    private final PhiAuditService auditService;
    private final Environment environment;

    private final SecureRandom random = new SecureRandom();

    public record OtpRequestResponse(String message, int expiresInSeconds, String devOtpPreview) {}
    public record PortalProfileDto(String publicId, String uhid, String fullName, String gender) {}
    public record PortalSessionResponse(String accessToken, long expiresInSeconds, String orgName, List<PortalProfileDto> profiles) {}

    @Transactional
    public OtpRequestResponse requestLoginOtp(String orgCode, String phone, String ip) {
        rateLimiterService.checkLimit("portal_otp:" + ip + ":" + phone, 5, Duration.ofMinutes(15));

        Organization org = orgRepository.findByCodeIgnoreCaseAndDeletedAtIsNull(orgCode.trim())
                .orElseThrow(() -> new ResourceNotFoundException("ORG_NOT_FOUND", "Hospital code not found"));

        String phoneHash = blindIndexService.hashPhone(org.getId(), phone);
        List<Patient> matches = patientRepository.searchPatients(org.getId(), "", phoneHash, PageRequest.of(0, 10))
                .getContent().stream().filter(p -> phoneHash.equals(p.getPhoneHash())).toList();

        if (matches.isEmpty()) {
            throw new ResourceNotFoundException("PATIENT_NOT_FOUND", "No patient registered with this mobile number.");
        }

        String otp = String.format("%06d", random.nextInt(1_000_000));
        OtpVerification entity = new OtpVerification();
        entity.setOrgId(org.getId());
        entity.setTargetHash(phoneHash);
        entity.setPurpose(OtpVerification.Purpose.PATIENT_PORTAL_LOGIN);
        entity.setOtpHash(sha256(otp));
        entity.setExpiresAt(Instant.now().plusSeconds(300));
        otpRepository.save(entity);

        TenantContext.setOrgId(org.getId());
        try {
            outboxPublisher.publish("PATIENT_PORTAL", phoneHash, "PORTAL_OTP_REQUESTED", Map.of("purpose", "LOGIN"));
        } finally {
            TenantContext.clear();
        }

        boolean isDev = environment.acceptsProfiles(Profiles.of("dev", "test"));
        if (isDev) {
            log.info("[DEV PORTAL OTP] org={} phone={} otp={}", org.getCode(), phone, otp);
        }
        return new OtpRequestResponse("OTP sent to registered mobile number.", 300, isDev ? otp : null);
    }

    @Transactional
    public PortalSessionResponse verifyLoginOtp(String orgCode, String phone, String otp) {
        Organization org = orgRepository.findByCodeIgnoreCaseAndDeletedAtIsNull(orgCode.trim())
                .orElseThrow(() -> new UnauthorizedException("INVALID_OTP", "error.invalid_mfa", "Invalid OTP"));

        String phoneHash = blindIndexService.hashPhone(org.getId(), phone);
        OtpVerification record = otpRepository
                .findFirstByOrgIdAndTargetHashAndPurposeAndVerifiedAtIsNullOrderByCreatedAtDesc(
                        org.getId(), phoneHash, OtpVerification.Purpose.PATIENT_PORTAL_LOGIN)
                .orElseThrow(() -> new UnauthorizedException("INVALID_OTP", "error.invalid_mfa", "Invalid or expired OTP"));

        if (Instant.now().isAfter(record.getExpiresAt()) || record.getAttempts() >= 5) {
            throw new UnauthorizedException("INVALID_OTP", "error.invalid_mfa", "OTP expired or max attempts exceeded");
        }

        if (!sha256(otp.trim()).equals(record.getOtpHash())) {
            record.setAttempts((byte) (record.getAttempts() + 1));
            otpRepository.save(record);
            throw new UnauthorizedException("INVALID_OTP", "error.invalid_mfa", "Incorrect OTP");
        }

        record.setVerifiedAt(Instant.now());
        otpRepository.save(record);

        List<Patient> familyProfiles = patientRepository.searchPatients(org.getId(), "", phoneHash,
                        PageRequest.of(0, 10))
                .getContent().stream().filter(p -> phoneHash.equals(p.getPhoneHash())).toList();

        if (familyProfiles.isEmpty()) {
            throw new ResourceNotFoundException("PATIENT_NOT_FOUND", "No patient profile linked");
        }

        Branch defaultBranch = branchRepository.findByOrgIdAndDeletedAtIsNull(org.getId()).stream().findFirst().orElseThrow();
        Patient primary = familyProfiles.get(0);

        String token = jwtService.issueAccessToken(
                primary.getId(),
                UUID.fromString(primary.getPublicId()),
                org.getId(),
                defaultBranch.getId(),
                Map.of(defaultBranch.getPublicId(), defaultBranch.getId()),
                Set.of("PATIENT"),
                Set.of("PATIENT_READ", "EMR_READ", "BILLING_READ", "APPT_READ", "APPT_WRITE"),
                primary.getPreferredLocale()
        );

        auditService.logEvent(org.getId(), defaultBranch.getId(), null, "PATIENT", primary.getId(),
                PhiAction.LOGIN_SUCCESS, "PATIENT_PORTAL", primary.getPublicId(), null);

        List<PortalProfileDto> profiles = familyProfiles.stream()
                .map(p -> new PortalProfileDto(p.getPublicId(), p.getUhid(), p.getFullName(), p.getGender().name()))
                .toList();

        return new PortalSessionResponse(token, jwtProperties.getAccessTokenTtlSeconds(), org.getName(), profiles);
    }

    @Transactional(readOnly = true)
    public List<ClinicalDtos.EncounterDetailDto> getMyEncounters(String patientPublicId) {
        return clinicalService.listEncounters(patientPublicId);
    }

    @Transactional(readOnly = true)
    public List<BillingDtos.InvoiceDto> getMyInvoices(String patientPublicId) {
        return billingService.listInvoices().stream()
                .filter(inv -> inv.patientPublicId().equals(patientPublicId))
                .toList();
    }

    private String sha256(String input) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 error", ex);
        }
    }
}
