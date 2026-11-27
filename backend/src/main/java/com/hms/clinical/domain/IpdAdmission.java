package com.hms.clinical.domain;

import com.hms.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Filter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ipd_admissions")
@Filter(name = "tenantFilter", condition = "org_id = :orgId")
@Getter
@Setter
@NoArgsConstructor
public class IpdAdmission extends TenantScopedEntity {

    public enum AdmissionType { PLANNED, EMERGENCY, OPD_TRANSFER }
    public enum Status { ADMITTED, DISCHARGED, TRANSFERRED_OUT, LAMA, DECEASED, CANCELLED }
    public enum PayerType { SELF_PAY, INSURANCE, CORPORATE, GOVT_SCHEME }

    @Column(name = "public_id", nullable = false, updatable = false, columnDefinition = "CHAR(36)")
    private String publicId = UUID.randomUUID().toString();

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    @Column(name = "admission_number", nullable = false, length = 40)
    private String admissionNumber;

    @Column(name = "patient_id", nullable = false)
    private Long patientId;

    @Column(name = "encounter_id", nullable = false)
    private Long encounterId;

    @Column(name = "admitting_doctor_id", nullable = false)
    private Long admittingDoctorId;

    @Column(name = "current_bed_id")
    private Long currentBedId;

    @Enumerated(EnumType.STRING)
    @Column(name = "admission_type", nullable = false, length = 20)
    private AdmissionType admissionType = AdmissionType.OPD_TRANSFER;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 25)
    private Status status = Status.ADMITTED;

    @Column(name = "is_mlc", nullable = false)
    private boolean mlc = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "payer_type", nullable = false, length = 20)
    private PayerType payerType = PayerType.SELF_PAY;

    @Column(name = "admitted_at", nullable = false)
    private Instant admittedAt = Instant.now();

    @Column(name = "expected_discharge_at")
    private Instant expectedDischargeAt;

    @Column(name = "discharged_at")
    private Instant dischargedAt;

    @Column(name = "provisional_diagnosis", length = 500)
    private String provisionalDiagnosis;

    @Version
    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;
}
