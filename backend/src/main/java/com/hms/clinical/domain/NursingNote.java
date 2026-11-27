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
@Table(name = "nursing_notes")
@Getter
@Setter
@NoArgsConstructor
public class NursingNote {

    public enum Shift { MORNING, EVENING, NIGHT }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "admission_id", nullable = false)
    private Long admissionId;

    @Column(name = "nurse_user_id", nullable = false)
    private Long nurseUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "shift", nullable = false, length = 15)
    private Shift shift;

    @Column(name = "note_text", nullable = false, columnDefinition = "TEXT")
    private String noteText;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();
}
