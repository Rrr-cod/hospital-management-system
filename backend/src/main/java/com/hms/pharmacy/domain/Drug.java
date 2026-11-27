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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "drugs")
@Getter
@Setter
@NoArgsConstructor
public class Drug {

    public enum DosageForm { TABLET, CAPSULE, SYRUP, INJECTION, OINTMENT, DROPS, INHALER, IV_FLUID, CONSUMABLE, OTHER }
    public enum ScheduleCategory { OTC, H, H1, X, G, NRX }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, updatable = false, columnDefinition = "CHAR(36)")
    private String publicId = UUID.randomUUID().toString();

    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "sku", nullable = false, length = 50)
    private String sku;

    @Column(name = "brand_name", nullable = false, length = 200)
    private String brandName;

    @Column(name = "generic_composition", nullable = false, length = 255)
    private String genericComposition;

    @Enumerated(EnumType.STRING)
    @Column(name = "dosage_form", nullable = false, length = 20)
    private DosageForm dosageForm;

    @Column(name = "strength", length = 80)
    private String strength;

    @Column(name = "manufacturer", length = 150)
    private String manufacturer;

    @Column(name = "hsn_code", nullable = false, length = 12)
    private String hsnCode;

    @Column(name = "gst_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal gstRate = new BigDecimal("12.00");

    @Enumerated(EnumType.STRING)
    @Column(name = "schedule_category", nullable = false, length = 10)
    private ScheduleCategory scheduleCategory = ScheduleCategory.H;

    @Column(name = "reorder_level", nullable = false)
    private int reorderLevel = 20;

    @Column(name = "unit_of_measure", nullable = false, length = 30)
    private String unitOfMeasure = "TAB";

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "deleted_at")
    private Instant deletedAt;
}
