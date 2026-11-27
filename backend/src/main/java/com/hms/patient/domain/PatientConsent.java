package com.hms.patient.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "patient_consents")
@Getter
@Setter
@NoArgsConstructor
public class PatientConsent {

    public enum Purpose {
        TREATMENT_CARE,
        SMS_REMINDERS,
        WHATSAPP_REMINDERS,
        ABDM_HEALTH_EXCHANGE,
        TELEMEDICINE,
        RESEARCH_ANONYMIZED
    }

    public enum CaptureChannel {
        RECEPTION_TABLET,
        PATIENT_PORTAL,
        PAPER_SCAN,
        OTP_VERIFIED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "patient_id", nullable = false)
    private Long patientId;

    @Enumerated(EnumType.STRING)
    @Column(name = "consent_purpose", nullable = false, length = 40)
    private Purpose consentPurpose;

    @Column(name = "policy_version", nullable = false, length = 20)
    private String policyVersion;

    @Column(name = "consent_language", nullable = false, length = 10)
    private String consentLanguage = "en";

    @Column(name = "is_granted", nullable = false)
    private boolean granted;

    @Enumerated(EnumType.STRING)
    @Column(name = "capture_channel", nullable = false, length = 30)
    private CaptureChannel captureChannel;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "granted_at", nullable = false)
    private Instant grantedAt = Instant.now();

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "captured_by")
    private Long capturedBy;
}
