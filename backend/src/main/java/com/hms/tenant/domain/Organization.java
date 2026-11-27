package com.hms.tenant.domain;

import com.hms.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "organizations")
@Getter
@Setter
@NoArgsConstructor
public class Organization extends BaseEntity {

    public enum PlanTier { CLINIC_STARTER, HOSPITAL_PRO, ENTERPRISE }
    public enum OrgStatus { ACTIVE, SUSPENDED, TRIAL, CHURNED }

    @Column(name = "public_id", nullable = false, updatable = false, columnDefinition = "CHAR(36)")
    private String publicId = UUID.randomUUID().toString();

    @Column(name = "code", nullable = false, length = 20)
    private String code;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "legal_name", length = 200)
    private String legalName;

    @Enumerated(EnumType.STRING)
    @Column(name = "plan_tier", nullable = false, length = 20)
    private PlanTier planTier = PlanTier.CLINIC_STARTER;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OrgStatus status = OrgStatus.TRIAL;

    @Column(name = "primary_contact_email", nullable = false, length = 255)
    private String primaryContactEmail;

    @Column(name = "primary_contact_phone", nullable = false, length = 30)
    private String primaryContactPhone;

    @Column(name = "abdm_hip_id", length = 64)
    private String abdmHipId;

    @Column(name = "abdm_hiu_id", length = 64)
    private String abdmHiuId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "settings", columnDefinition = "JSON")
    private Map<String, Object> settings;

    @Column(name = "deleted_at")
    private Instant deletedAt;
}
