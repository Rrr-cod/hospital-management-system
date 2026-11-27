package com.hms.lab.domain;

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
@Table(name = "lab_order_items")
@Getter
@Setter
@NoArgsConstructor
public class LabOrderItem {

    public enum Status { ORDERED, COLLECTED, RECEIVED, PROCESSING, ENTERED, VERIFIED, CANCELLED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, updatable = false, columnDefinition = "CHAR(36)")
    private String publicId = UUID.randomUUID().toString();

    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "lab_order_id", nullable = false)
    private Long labOrderId;

    @Column(name = "lab_test_id", nullable = false)
    private Long labTestId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private Status status = Status.ORDERED;

    @Column(name = "verified_by")
    private Long verifiedBy;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "report_pdf_s3_key", length = 512)
    private String reportPdfS3Key;
}
