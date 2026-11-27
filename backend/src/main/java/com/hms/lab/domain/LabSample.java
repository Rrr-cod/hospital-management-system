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

@Entity
@Table(name = "lab_samples")
@Getter
@Setter
@NoArgsConstructor
public class LabSample {

    public enum SampleStatus { COLLECTED, RECEIVED_IN_LAB, REJECTED, DISPOSED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    @Column(name = "lab_order_item_id", nullable = false, unique = true)
    private Long labOrderItemId;

    @Column(name = "barcode", nullable = false, length = 64)
    private String barcode;

    @Enumerated(EnumType.STRING)
    @Column(name = "sample_status", nullable = false, length = 20)
    private SampleStatus sampleStatus = SampleStatus.COLLECTED;

    @Column(name = "rejection_reason", length = 255)
    private String rejectionReason;

    @Column(name = "collected_by", nullable = false)
    private Long collectedBy;

    @Column(name = "collected_at", nullable = false)
    private Instant collectedAt = Instant.now();

    @Column(name = "received_by")
    private Long receivedBy;

    @Column(name = "received_at")
    private Instant receivedAt;
}
