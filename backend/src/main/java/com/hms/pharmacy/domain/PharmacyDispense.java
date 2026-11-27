package com.hms.pharmacy.domain;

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
import java.util.UUID;

@Entity
@Table(name = "pharmacy_dispenses")
@Getter
@Setter
@NoArgsConstructor
public class PharmacyDispense {

    public enum Status { COMPLETED, RETURNED, PARTIALLY_RETURNED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, updatable = false, columnDefinition = "CHAR(36)")
    private String publicId = UUID.randomUUID().toString();

    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    @Column(name = "dispense_number", nullable = false, length = 50)
    private String dispenseNumber;

    @Column(name = "patient_id")
    private Long patientId;

    @Column(name = "walkin_customer_name", length = 150)
    private String walkinCustomerName;

    @Column(name = "prescription_id")
    private Long prescriptionId;

    @Column(name = "admission_id")
    private Long admissionId;

    @Column(name = "prescribing_doctor_name", length = 150)
    private String prescribingDoctorName;

    @Column(name = "invoice_id")
    private Long invoiceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 25)
    private Status status = Status.COMPLETED;

    @Column(name = "dispensed_by", nullable = false)
    private Long dispensedBy;

    @Column(name = "dispensed_at", nullable = false)
    private Instant dispensedAt = Instant.now();
}
