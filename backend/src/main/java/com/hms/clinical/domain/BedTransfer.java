package com.hms.clinical.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "bed_transfers")
@Getter
@Setter
@NoArgsConstructor
public class BedTransfer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "admission_id", nullable = false)
    private Long admissionId;

    @Column(name = "from_bed_id")
    private Long fromBedId;

    @Column(name = "to_bed_id", nullable = false)
    private Long toBedId;

    @Column(name = "reason", length = 255)
    private String reason;

    @Column(name = "transferred_by", nullable = false)
    private Long transferredBy;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt = Instant.now();

    @Column(name = "ended_at")
    private Instant endedAt;
}
