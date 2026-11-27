package com.hms.patient.domain;

import com.hms.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Filter;

import java.time.Instant;

@Entity
@Table(name = "abdm_links")
@Filter(name = "tenantFilter", condition = "org_id = :orgId")
@Getter
@Setter
@NoArgsConstructor
public class AbdmLink extends TenantScopedEntity {

    public enum VerificationStatus { UNVERIFIED, VERIFIED_OTP, VERIFIED_DEMO, FAILED }

    @Column(name = "patient_id", nullable = false)
    private Long patientId;

    @Column(name = "abha_number_enc", columnDefinition = "VARBINARY(256)")
    private byte[] abhaNumberEnc;

    @Column(name = "abha_number_hash", columnDefinition = "CHAR(64)")
    private String abhaNumberHash;

    @Column(name = "abha_address", length = 100)
    private String abhaAddress;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 30)
    private VerificationStatus verificationStatus = VerificationStatus.UNVERIFIED;

    @Column(name = "kyc_verified_at")
    private Instant kycVerifiedAt;
}
