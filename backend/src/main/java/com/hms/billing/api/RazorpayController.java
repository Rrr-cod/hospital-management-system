package com.hms.billing.api;

import com.hms.billing.dto.BillingDtos;
import com.hms.billing.service.RazorpayPaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class RazorpayController {

    private final RazorpayPaymentService razorpayService;

    public record VerifyRazorpayBody(
            @NotBlank String razorpayOrderId,
            @NotBlank String razorpayPaymentId,
            @NotBlank String razorpaySignature,
            @NotNull @DecimalMin("0.01") BigDecimal amount
    ) {}

    @PostMapping("/billing/invoices/{publicId}/razorpay-order")
    @PreAuthorize("hasAuthority('PAYMENT_COLLECT') or hasRole('PATIENT')")
    public ResponseEntity<RazorpayPaymentService.RazorpayOrderResponse> createOrder(@PathVariable String publicId) {
        return ResponseEntity.ok(razorpayService.createOrder(publicId));
    }

    @PostMapping("/billing/invoices/{publicId}/razorpay-verify")
    @PreAuthorize("hasAuthority('PAYMENT_COLLECT') or hasRole('PATIENT')")
    public ResponseEntity<BillingDtos.InvoiceDto> verifyPayment(
            @PathVariable String publicId,
            @Valid @RequestBody VerifyRazorpayBody body
    ) {
        return ResponseEntity.ok(razorpayService.verifyAndCapture(
                publicId, body.razorpayOrderId(), body.razorpayPaymentId(), body.razorpaySignature(), body.amount()));
    }

    @PostMapping("/webhooks/razorpay")
    public ResponseEntity<Map<String, Object>> webhook(
            @RequestHeader(value = "X-Razorpay-Event-Id", defaultValue = "evt_unknown") String eventId,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestBody String rawPayload
    ) {
        boolean verified = razorpayService.processWebhook(eventId, "payment.captured", rawPayload, signature);
        return ResponseEntity.ok(Map.of("received", true, "signatureVerified", verified));
    }
}
