package com.hms.pharmacy.dto;

import com.hms.pharmacy.domain.Drug;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class PharmacyDtos {

    private PharmacyDtos() {}

    public record CreateDrugRequest(
            @NotBlank String sku,
            @NotBlank String brandName,
            @NotBlank String genericComposition,
            @NotNull Drug.DosageForm dosageForm,
            String strength,
            String manufacturer,
            @NotBlank String hsnCode,
            @NotNull BigDecimal gstRate,
            @NotNull Drug.ScheduleCategory scheduleCategory,
            int reorderLevel,
            String unitOfMeasure
    ) {}

    public record DrugDto(
            Long id,
            String publicId,
            String sku,
            String brandName,
            String genericComposition,
            Drug.DosageForm dosageForm,
            String strength,
            String hsnCode,
            BigDecimal gstRate,
            Drug.ScheduleCategory scheduleCategory,
            int reorderLevel,
            int totalAvailableStock
    ) {}

    public record ReceiveBatchRequest(
            @NotBlank String drugPublicId,
            @NotBlank String batchNumber,
            @NotNull LocalDate expiryDate,
            @NotNull @DecimalMin("0.01") BigDecimal purchaseRate,
            @NotNull @DecimalMin("0.01") BigDecimal mrp,
            @NotNull @DecimalMin("0.01") BigDecimal sellingPrice,
            @Min(1) int quantity
    ) {}

    public record BatchStockDto(
            String publicId,
            String drugPublicId,
            String brandName,
            String sku,
            Drug.ScheduleCategory scheduleCategory,
            String batchNumber,
            LocalDate expiryDate,
            BigDecimal mrp,
            BigDecimal sellingPrice,
            BigDecimal gstRate,
            int qtyAvailable,
            boolean expiringSoon
    ) {}

    public record DispenseItemRequest(
            @NotBlank String drugPublicId,
            @Min(1) int quantity
    ) {}

    public record DispenseRequest(
            String patientPublicId,
            String walkinCustomerName,
            String prescribingDoctorName,
            @NotEmpty @Valid List<DispenseItemRequest> items
    ) {}

    public record DispenseAllocationDto(
            String drugName,
            String batchNumber,
            LocalDate expiryDate,
            int quantity,
            BigDecimal mrp,
            BigDecimal unitPrice,
            BigDecimal gstRate,
            BigDecimal gstAmount,
            BigDecimal lineTotal
    ) {}

    public record DispenseResponse(
            String publicId,
            String dispenseNumber,
            String patientName,
            String prescribingDoctorName,
            BigDecimal grandTotal,
            BigDecimal totalGst,
            Instant dispensedAt,
            List<DispenseAllocationDto> allocations
    ) {}

    public record ScheduleH1EntryDto(
            String dispenseNumber,
            Instant dispensedAt,
            String patientOrCustomer,
            String prescribingDoctorName,
            String drugName,
            Drug.ScheduleCategory scheduleCategory,
            String batchNumber,
            int quantity
    ) {}
}
