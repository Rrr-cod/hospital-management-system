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
@Table(name = "encounter_diagnoses")
@Getter
@Setter
@NoArgsConstructor
public class EncounterDiagnosis {

    public enum DiagnosisType { PROVISIONAL, PRIMARY, SECONDARY, RULED_OUT }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "encounter_id", nullable = false)
    private Long encounterId;

    @Column(name = "icd10_code", length = 16)
    private String icd10Code;

    @Column(name = "diagnosis_text", nullable = false, length = 255)
    private String diagnosisText;

    @Enumerated(EnumType.STRING)
    @Column(name = "diagnosis_type", nullable = false, length = 20)
    private DiagnosisType diagnosisType = DiagnosisType.PRIMARY;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
