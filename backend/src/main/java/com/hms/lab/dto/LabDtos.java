package com.hms.lab.dto;

import com.hms.lab.domain.LabOrder;
import com.hms.lab.domain.LabOrderItem;
import com.hms.lab.domain.LabResult;
import com.hms.lab.domain.LabTest;
import com.hms.lab.domain.LabTestParameter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class LabDtos {

    private LabDtos() {}

    public record LabParameterDto(
            Long id,
            String paramCode,
            String paramName,
            String unit,
            LabTestParameter.ResultType resultType,
            String refRangeMale,
            String refRangeFemale,
            BigDecimal criticalLow,
            BigDecimal criticalHigh
    ) {}

    public record LabTestDto(
            String publicId,
            String code,
            String name,
            String category,
            LabTest.SampleType sampleType,
            int turnaroundHours,
            BigDecimal basePrice,
            List<LabParameterDto> parameters
    ) {}

    public record CreateLabOrderRequest(
            @NotBlank String patientPublicId,
            String doctorPublicId,
            @NotNull LabOrder.Priority priority,
            String clinicalNotes,
            @NotEmpty List<String> testPublicIds
    ) {}

    public record LabResultItemInput(
            @NotNull Long parameterId,
            @NotBlank String resultValue,
            BigDecimal numericValue,
            String techRemarks
    ) {}

    public record EnterResultsRequest(@NotEmpty @Valid List<LabResultItemInput> results) {}

    public record LabResultDto(
            Long parameterId,
            String paramName,
            String unit,
            String refRange,
            String resultValue,
            BigDecimal numericValue,
            LabResult.AbnormalFlag abnormalFlag,
            String techRemarks
    ) {}

    public record LabOrderItemDto(
            String publicId,
            String testName,
            String testCode,
            LabTest.SampleType sampleType,
            LabOrderItem.Status status,
            String sampleBarcode,
            Instant verifiedAt,
            List<LabResultDto> results
    ) {}

    public record LabOrderDto(
            String publicId,
            String orderNumber,
            String patientPublicId,
            String patientUhid,
            String patientName,
            LabOrder.Priority priority,
            LabOrder.Status status,
            String clinicalNotes,
            Instant orderedAt,
            List<LabOrderItemDto> items
    ) {}
}
