package com.hms.billing.api;

import com.hms.billing.dto.BillingDtos.*;
import com.hms.billing.service.BillingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/billing")
@RequiredArgsConstructor
public class BillingController {

    private final BillingService billingService;

    @GetMapping("/tariffs")
    @PreAuthorize("hasAuthority('TARIFF_READ')")
    public ResponseEntity<List<PayerTariffDto>> listTariffs() {
        return ResponseEntity.ok(billingService.listTariffs());
    }

    @GetMapping("/services")
    @PreAuthorize("hasAuthority('TARIFF_READ')")
    public ResponseEntity<List<ServiceCatalogDto>> listServices() {
        return ResponseEntity.ok(billingService.listServices());
    }

    @GetMapping("/invoices")
    @PreAuthorize("hasAuthority('BILLING_READ')")
    public ResponseEntity<List<InvoiceDto>> listInvoices() {
        return ResponseEntity.ok(billingService.listInvoices());
    }

    @PostMapping("/invoices")
    @PreAuthorize("hasAuthority('BILLING_WRITE')")
    public ResponseEntity<InvoiceDto> createInvoice(@Valid @RequestBody CreateInvoiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(billingService.createInvoice(request));
    }

    @PostMapping("/invoices/{publicId}/finalize")
    @PreAuthorize("hasAuthority('BILLING_FINALIZE')")
    public ResponseEntity<InvoiceDto> finalizeInvoice(@PathVariable String publicId) {
        return ResponseEntity.ok(billingService.finalizeInvoice(publicId));
    }

    @PostMapping("/invoices/{publicId}/payments")
    @PreAuthorize("hasAuthority('PAYMENT_COLLECT')")
    public ResponseEntity<InvoiceDto> collectPayment(
            @PathVariable String publicId,
            @Valid @RequestBody CollectPaymentRequest request
    ) {
        return ResponseEntity.ok(billingService.collectPayment(publicId, request));
    }

    @PostMapping("/invoices/{publicId}/credit-notes")
    @PreAuthorize("hasAuthority('BILLING_REFUND')")
    public ResponseEntity<CreditNoteDto> issueCreditNote(
            @PathVariable String publicId,
            @Valid @RequestBody CreateCreditNoteRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(billingService.issueCreditNote(publicId, request));
    }

    @GetMapping("/gst-summary")
    @PreAuthorize("hasAuthority('BILLING_READ')")
    public ResponseEntity<List<GstSummaryRow>> gstSummary() {
        return ResponseEntity.ok(billingService.getGstSummary());
    }

    @GetMapping("/invoices/{publicId}/pdf")
    @PreAuthorize("hasAuthority('BILLING_READ')")
    public ResponseEntity<byte[]> invoicePdf(@PathVariable String publicId) {
        byte[] pdf = billingService.generateInvoicePdf(publicId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"invoice-" + publicId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
