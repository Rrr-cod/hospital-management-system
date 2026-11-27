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
import java.util.UUID;

@Entity
@Table(name = "wards")
@Getter
@Setter
@NoArgsConstructor
public class Ward {

    public enum WardType { GENERAL, SEMI_PRIVATE, PRIVATE, DELUXE, ICU, NICU, PICU, MATERNITY, ISOLATION }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, updatable = false, columnDefinition = "CHAR(36)")
    private String publicId = UUID.randomUUID().toString();

    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    @Column(name = "code", nullable = false, length = 30)
    private String code;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "ward_type", nullable = false, length = 20)
    private WardType wardType;

    @Column(name = "floor_label", length = 50)
    private String floorLabel;

    @Column(name = "daily_bed_charge", nullable = false, precision = 12, scale = 2)
    private BigDecimal dailyBedCharge = BigDecimal.ZERO;

    @Column(name = "daily_nursing_charge", nullable = false, precision = 12, scale = 2)
    private BigDecimal dailyNursingCharge = BigDecimal.ZERO;

    @Column(name = "is_icu", nullable = false)
    private boolean icu = false;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;
}
