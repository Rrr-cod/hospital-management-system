package com.hms.appointment.domain;

import com.hms.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Filter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "doctor_profiles")
@Filter(name = "tenantFilter", condition = "org_id = :orgId")
@Getter
@Setter
@NoArgsConstructor
public class DoctorProfile extends TenantScopedEntity {

    @Column(name = "public_id", nullable = false, updatable = false, columnDefinition = "CHAR(36)")
    private String publicId = UUID.randomUUID().toString();

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "department_id", nullable = false)
    private Long departmentId;

    @Column(name = "registration_council", nullable = false, length = 100)
    private String registrationCouncil;

    @Column(name = "registration_number", nullable = false, length = 100)
    private String registrationNumber;

    @Column(name = "qualification", nullable = false, length = 200)
    private String qualification;

    @Column(name = "specialization", nullable = false, length = 150)
    private String specialization;

    @Column(name = "default_slot_minutes", nullable = false)
    private int defaultSlotMinutes = 15;

    @Column(name = "consultation_fee", nullable = false, precision = 12, scale = 2)
    private BigDecimal consultationFee = BigDecimal.ZERO;

    @Column(name = "followup_fee", nullable = false, precision = 12, scale = 2)
    private BigDecimal followupFee = BigDecimal.ZERO;

    @Column(name = "followup_validity_days", nullable = false)
    private int followupValidityDays = 7;

    @Column(name = "is_available_online", nullable = false)
    private boolean availableOnline = true;
}
