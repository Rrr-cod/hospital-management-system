package com.hms.clinical.domain;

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
@Table(name = "discharge_summaries")
@Getter
@Setter
@NoArgsConstructor
public class DischargeSummary {

    public enum DischargeCondition { IMPROVED, CURED, UNCHANGED, REFERRED, LAMA, EXPIRED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, updatable = false, columnDefinition = "CHAR(36)")
    private String publicId = java.util.UUID.randomUUID().toString();

    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "admission_id", nullable = false)
    private Long admissionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "discharge_condition", nullable = false, length = 20)
    private DischargeCondition dischargeCondition;

    @Column(name = "final_diagnosis", nullable = false, columnDefinition = "TEXT")
    private String finalDiagnosis;

    @Column(name = "hospital_course", nullable = false, columnDefinition = "TEXT")
    private String hospitalCourse;

    @Column(name = "discharge_medications_text", columnDefinition = "TEXT")
    private String dischargeMedicationsText;

    @Column(name = "followup_instructions", columnDefinition = "TEXT")
    private String followupInstructions;

    @Column(name = "is_finalized", nullable = false)
    private boolean finalized = false;

    @Column(name = "finalized_by")
    private Long finalizedBy;

    @Column(name = "finalized_at")
    private Instant finalizedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
