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

import java.math.BigDecimal;

@Entity
@Table(name = "prescription_items")
@Getter
@Setter
@NoArgsConstructor
public class PrescriptionItem {

    public enum Route { ORAL, IV, IM, SC, TOPICAL, INHALATION, OPHTHALMIC, OTIC, NASAL, RECTAL, OTHER }
    public enum Timing { BEFORE_FOOD, AFTER_FOOD, WITH_FOOD, EMPTY_STOMACH, BEDTIME, ANYTIME }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "prescription_id", nullable = false)
    private Long prescriptionId;

    @Column(name = "drug_id")
    private Long drugId;

    @Column(name = "drug_name_display", nullable = false, length = 200)
    private String drugNameDisplay;

    @Column(name = "dosage", nullable = false, length = 60)
    private String dosage;

    @Column(name = "frequency", nullable = false, length = 40)
    private String frequency;

    @Enumerated(EnumType.STRING)
    @Column(name = "route", nullable = false, length = 20)
    private Route route = Route.ORAL;

    @Enumerated(EnumType.STRING)
    @Column(name = "timing", nullable = false, length = 20)
    private Timing timing = Timing.AFTER_FOOD;

    @Column(name = "duration_days", nullable = false)
    private int durationDays;

    @Column(name = "quantity_prescribed", nullable = false, precision = 10, scale = 2)
    private BigDecimal quantityPrescribed;

    @Column(name = "instructions", length = 255)
    private String instructions;
}
