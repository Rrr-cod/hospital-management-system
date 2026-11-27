package com.hms.billing.dto;

import com.hms.billing.domain.CreditNote;
import com.hms.billing.domain.Invoice;
import com.hms.billing.domain.InvoiceItem;
import com.hms.billing.domain.PayerTariff;
import com.hms.billing.domain.Payment;
import com.hms.billing.domain.ServiceCatalog;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class BillingDtos {

    private BillingDtos() {}

    public record PayerTariffDto(String publicId, String code, String name, PayerTariff.PayerType payerType, boolean defaultTariff) {}

    public record ServiceCatalogDto(String publicId, String code, String name, ServiceCatalog.Category category, String sacHsnCode, BigDecimal basePrice, BigDecimal gstRate) {}

    public record CreateInvoiceItemInput(
            String servicePublicId,
            @NotNull InvoiceItem.ItemType itemType,
            String description,
            @NotNull @DecimalMin("0.01") BigDecimal quantity,
            BigDecimal overrideUnitPrice,
            BigDecimal discountAmount
    ) {}

    public record CreateInvoiceRequest(
            @NotBlank String patientPublicId,
            String tariffPublicId,
            @NotNull Invoice.InvoiceType invoiceType,
            BigDecimal payerShareAmount,
            @NotEmpty @Valid List<CreateInvoiceItemInput> items
    ) {}

    public record InvoiceItemDto(
            Long id,
            InvoiceItem.ItemType itemType,
            String description,
            String sacHsnCode,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal discountAmount,
            BigDecimal taxableAmount,
            BigDecimal gstRate,
            BigDecimal cgstAmount,
            BigDecimal sgstAmount,
            BigDecimal lineTotal
    ) {}

    public record PaymentDto(
            String publicId,
            String receiptNumber,
            Payment.PaymentMode paymentMode,
            BigDecimal amount,
            Payment.Status status,
            String externalReference,
            Instant paidAt
    ) {}

    public record InvoiceDto(
            String publicId,
            String invoiceNumber,
            String financialYear,
            String patientPublicId,
            String patientUhid,
            String patientName,
            Invoice.InvoiceType invoiceType,
            Invoice.Status status,
            BigDecimal subtotalAmount,
            BigDecimal discountAmount,
            BigDecimal cgstAmount,
            BigDecimal sgstAmount,
            BigDecimal totalAmount,
            BigDecimal patientPayableAmount,
            BigDecimal payerPayableAmount,
            BigDecimal paidAmount,
            BigDecimal balanceDue,
            Instant finalizedAt,
            Instant createdAt,
            List<InvoiceItemDto> items,
            List<PaymentDto> payments
    ) {}

    public record CollectPaymentRequest(
            @NotNull Payment.PaymentMode paymentMode,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            String externalReference,
            String remarks
    ) {}

    public record CreateCreditNoteRequest(
            @NotBlank String reason,
            @NotNull @DecimalMin("0.01") BigDecimal refundAmount,
            @NotNull CreditNote.RefundMode refundMode
    ) {}

    public record CreditNoteDto(
            String publicId,
            String creditNoteNumber,
            String reason,
            BigDecimal refundAmount,
            CreditNote.RefundMode refundMode,
            Instant issuedAt
    ) {}

    public record GstSummaryRow(
            String sacHsnCode,
            BigDecimal gstRate,
            BigDecimal taxableValue,
            BigDecimal cgstAmount,
            BigDecimal sgstAmount,
            BigDecimal totalValue
    ) {}
}
