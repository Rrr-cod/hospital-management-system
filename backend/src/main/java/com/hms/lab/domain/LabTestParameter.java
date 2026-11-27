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

@Entity
@Table(name = "lab_test_parameters")
@Getter
@Setter
@NoArgsConstructor
public class LabTestParameter {

    public enum ResultType { NUMERIC, TEXT, OPTION_LIST }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "lab_test_id", nullable = false)
    private Long labTestId;

    @Column(name = "param_code", nullable = false, length = 40)
    private String paramCode;

    @Column(name = "param_name", nullable = false, length = 150)
    private String paramName;

    @Column(name = "unit", length = 40)
    private String unit;

    @Enumerated(EnumType.STRING)
    @Column(name = "result_type", nullable = false, length = 20)
    private ResultType resultType = ResultType.NUMERIC;

    @Column(name = "ref_range_male", length = 100)
    private String refRangeMale;

    @Column(name = "ref_range_female", length = 100)
    private String refRangeFemale;

    @Column(name = "ref_range_child", length = 100)
    private String refRangeChild;

    @Column(name = "critical_low", precision = 12, scale = 3)
    private BigDecimal criticalLow;

    @Column(name = "critical_high", precision = 12, scale = 3)
    private BigDecimal criticalHigh;

    @Column(name = "display_order", nullable = false)
    private int displayOrder = 1;
}
