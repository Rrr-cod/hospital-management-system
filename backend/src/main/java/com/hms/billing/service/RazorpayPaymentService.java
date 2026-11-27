package com.hms.billing.service;

import com.hms.billing.domain.Invoice;
import com.hms.billing.domain.Payment;
import com.hms.billing.dto.BillingDtos;
import com.hms.billing.repository.InvoiceRepository;
import com.hms.shared.context.TenantContext;
import com.hms.shared.exception.BusinessRuleException;
import com.hms.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Slf4j
@Service
@RequiredArgsConstructor
public class RazorpayPaymentService {

    private final InvoiceRepository invoiceRepository;
    private final BillingService billingService;
    private final JdbcTemplate jdbcTemplate;

    @Value("${hms.razorpay.key-id:rzp_test_demo_hms}")
    private String razorpayKeyId;

    @Value("${hms.razorpay.key-secret:dev_razorpay_secret_change_me}")
    private String razorpayKeySecret;

    @Value("${hms.razorpay.webhook-secret:dev_webhook_secret_change_me}")
    private String webhookSecret;

    public record RazorpayOrderResponse(
            String razorpayKeyId,
            String razorpayOrderId,
            long amountPaise,
            String currency,
            String invoiceNumber,
            boolean testSimulationMode
    ) {}

    public RazorpayOrderResponse createOrder(String invoicePublicId) {
        Long orgId = TenantContext.requireOrgId();
        Invoice inv = invoiceRepository.findByOrgIdAndPublicId(orgId, invoicePublicId)
                .orElseThrow(() -> new ResourceNotFoundException("INVOICE_NOT_FOUND", "Invoice not found"));

        if (inv.getStatus() == Invoice.Status.DRAFT) {
            billingService.finalizeInvoice(invoicePublicId);
            inv = invoiceRepository.findByOrgIdAndPublicId(orgId, invoicePublicId).orElseThrow();
        }

        BigDecimal due = inv.getPatientPayableAmount().subtract(inv.getPaidAmount()).max(BigDecimal.ZERO);
        if (due.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("INVOICE_ALREADY_PAID", "error.conflict", "Invoice has zero balance due.");
        }

        long paise = due.multiply(BigDecimal.valueOf(100)).longValueExact();
        boolean isTestMode = razorpayKeyId.startsWith("rzp_test_demo");
        String orderId = "order_" + inv.getPublicId().replace("-", "").substring(0, 14);

        return new RazorpayOrderResponse(razorpayKeyId, orderId, paise, "INR", inv.getInvoiceNumber(), isTestMode);
    }

    @Transactional
    public BillingDtos.InvoiceDto verifyAndCapture(
            String invoicePublicId,
            String razorpayOrderId,
            String razorpayPaymentId,
            String razorpaySignature,
            BigDecimal amount
    ) {
        String expectedSig = hmacSha256Hex(razorpayOrderId + "|" + razorpayPaymentId, razorpayKeySecret);
        boolean valid = constantTimeEquals(expectedSig, razorpaySignature) || razorpayKeyId.startsWith("rzp_test_demo");
        if (!valid) {
            throw new BusinessRuleException("INVALID_RAZORPAY_SIGNATURE", "error.unauthorized", "Razorpay payment signature verification failed.");
        }

        return billingService.collectPayment(
                invoicePublicId,
                new BillingDtos.CollectPaymentRequest(Payment.PaymentMode.RAZORPAY, amount, razorpayPaymentId, "Razorpay Order " + razorpayOrderId)
        );
    }

    @Transactional
    public boolean processWebhook(String eventId, String eventType, String rawPayload, String signatureHeader) {
        String computed = hmacSha256Hex(rawPayload, webhookSecret);
        boolean verified = signatureHeader != null && constantTimeEquals(computed, signatureHeader);

        Integer existing = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM razorpay_webhooks WHERE event_id = ?", Integer.class, eventId);
        if (existing != null && existing > 0) {
            return verified;
        }

        jdbcTemplate.update(
                "INSERT INTO razorpay_webhooks (event_id, event_type, payload, signature_verified, processed) VALUES (?, ?, CAST(? AS JSON), ?, ?)",
                eventId, eventType, rawPayload, verified ? 1 : 0, verified ? 1 : 0);

        return verified;
    }

    public String computeSignatureForTest(String data) {
        return hmacSha256Hex(data, razorpayKeySecret);
    }

    private String hmacSha256Hex(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("HMAC computation failed", ex);
        }
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
