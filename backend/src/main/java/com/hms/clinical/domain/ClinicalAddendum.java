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
@Table(name = "clinical_addendums")
@Getter
@Setter
@NoArgsConstructor
public class ClinicalAddendum {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "encounter_id", nullable = false)
    private Long encounterId;

    @Column(name = "author_user_id", nullable = false)
    private Long authorUserId;

    @Column(name = "reason", nullable = false, length = 255)
    private String reason;

    @Column(name = "addendum_text", nullable = false, columnDefinition = "TEXT")
    private String addendumText;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
