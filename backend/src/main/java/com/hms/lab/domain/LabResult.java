package com.hms.lab.domain;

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

@Entity
@Table(name = "lab_results")
@Getter
@Setter
@NoArgsConstructor
public class LabResult {

    public enum AbnormalFlag { NORMAL, LOW, HIGH, CRITICAL_LOW, CRITICAL_HIGH }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "lab_order_item_id", nullable = false)
    private Long labOrderItemId;

    @Column(name = "parameter_id", nullable = false)
    private Long parameterId;

    @Column(name = "result_value", nullable = false, length = 255)
    private String resultValue;

    @Column(name = "numeric_value", precision = 12, scale = 3)
    private BigDecimal numericValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "abnormal_flag", nullable = false, length = 20)
    private AbnormalFlag abnormalFlag = AbnormalFlag.NORMAL;

    @Column(name = "tech_remarks", length = 255)
    private String techRemarks;

    @Column(name = "entered_by", nullable = false)
    private Long enteredBy;

    @Column(name = "entered_at", nullable = false)
    private Instant enteredAt = Instant.now();
}
