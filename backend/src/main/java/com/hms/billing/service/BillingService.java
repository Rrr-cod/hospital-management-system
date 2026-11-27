package com.hms.billing.service;

import com.hms.billing.domain.*;
import com.hms.billing.dto.BillingDtos.*;
import com.hms.billing.repository.*;
import com.hms.patient.domain.Patient;
import com.hms.patient.service.PatientService;
import com.hms.shared.audit.AuditPhi;
import com.hms.shared.audit.PhiAction;
import com.hms.shared.audit.PhiAuditService;
import com.hms.shared.context.TenantContext;
import com.hms.shared.exception.BusinessRuleException;
import com.hms.shared.exception.ResourceNotFoundException;
import com.hms.shared.pdf.PdfGeneratorService;
import com.hms.shared.util.FinancialYearUtil;
import com.hms.tenant.domain.Branch;
import com.hms.tenant.repository.BranchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BillingService {

    private final PayerTariffRepository tariffRepository;
    private final ServiceCatalogRepository serviceCatalogRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceItemRepository invoiceItemRepository;
    private final PaymentRepository paymentRepository;
    private final CreditNoteRepository creditNoteRepository;
    private final PatientService patientService;
    private final BranchRepository branchRepository;
    private final JdbcTemplate jdbcTemplate;
    private final PdfGeneratorService pdfGeneratorService;
    private final PhiAuditService auditService;

    @Transactional(readOnly = true)
    public List<PayerTariffDto> listTariffs() {
        Long orgId = TenantContext.requireOrgId();
        return tariffRepository.findByOrgIdAndActiveTrueOrderByNameAsc(orgId).stream()
                .map(t -> new PayerTariffDto(t.getPublicId(), t.getCode(), t.getName(), t.getPayerType(), t.isDefaultTariff()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ServiceCatalogDto> listServices() {
        Long orgId = TenantContext.requireOrgId();
        return serviceCatalogRepository.findByOrgIdAndActiveTrueOrderByNameAsc(orgId).stream()
                .map(s -> new ServiceCatalogDto(s.getPublicId(), s.getCode(), s.getName(), s.getCategory(), s.getSacHsnCode(), s.getBasePrice(), s.getGstRate()))
                .toList();
    }

    @Transactional
    public InvoiceDto createInvoice(CreateInvoiceRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        Long actorId = TenantContext.requireUserId();

        Patient patient = patientService.requireEntityByPublicId(orgId, req.patientPublicId());
        PayerTariff tariff = (req.tariffPublicId() != null && !req.tariffPublicId().isBlank())
                ? tariffRepository.findByOrgIdAndPublicId(orgId, req.tariffPublicId())
                .orElseThrow(() -> new ResourceNotFoundException("TARIFF_NOT_FOUND", "Tariff not found"))
                : null;

        Invoice inv = new Invoice();
        inv.setOrgId(orgId);
        inv.setBranchId(branchId);
        inv.setFinancialYear(FinancialYearUtil.currentFinancialYear(Instant.now()));
        inv.setPatientId(patient.getId());
        inv.setTariffId(tariff != null ? tariff.getId() : null);
        inv.setInvoiceType(req.invoiceType());
        inv.setStatus(Invoice.Status.DRAFT);
        inv.setCreatedBy(actorId);
        inv = invoiceRepository.save(inv);

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal totalDiscount = BigDecimal.ZERO;
        BigDecimal totalCgst = BigDecimal.ZERO;
        BigDecimal totalSgst = BigDecimal.ZERO;

        for (CreateInvoiceItemInput line : req.items()) {
            ServiceCatalog svc = (line.servicePublicId() != null && !line.servicePublicId().isBlank())
                    ? serviceCatalogRepository.findByOrgIdAndPublicId(orgId, line.servicePublicId())
                    .orElseThrow(() -> new ResourceNotFoundException("SERVICE_NOT_FOUND", "Service not found"))
                    : null;

            BigDecimal unitPrice = svc != null
                    ? resolveTariffRate(orgId, tariff != null ? tariff.getId() : null, svc)
                    : (line.overrideUnitPrice() != null ? line.overrideUnitPrice() : BigDecimal.ZERO);

            String description = line.description() != null && !line.description().isBlank()
                    ? line.description().trim()
                    : (svc != null ? svc.getName() : "Clinical Service");
            String sacHsn = svc != null ? svc.getSacHsnCode() : "999312";
            BigDecimal gstRate = svc != null ? svc.getGstRate() : BigDecimal.ZERO;

            BigDecimal gross = unitPrice.multiply(line.quantity()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal disc = line.discountAmount() != null ? line.discountAmount().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
            BigDecimal taxable = gross.subtract(disc).max(BigDecimal.ZERO);
            BigDecimal totalLineGst = taxable.multiply(gstRate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal cgst = totalLineGst.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
            BigDecimal sgst = totalLineGst.subtract(cgst);
            BigDecimal lineTotal = taxable.add(cgst).add(sgst);

            InvoiceItem item = new InvoiceItem();
            item.setOrgId(orgId);
            item.setInvoiceId(inv.getId());
            item.setItemType(line.itemType());
            item.setReferenceId(svc != null ? svc.getId() : null);
            item.setDescription(description);
            item.setSacHsnCode(sacHsn);
            item.setQuantity(line.quantity());
            item.setUnitPrice(unitPrice);
            item.setDiscountAmount(disc);
            item.setTaxableAmount(taxable);
            item.setGstRate(gstRate);
            item.setCgstAmount(cgst);
            item.setSgstAmount(sgst);
            item.setLineTotal(lineTotal);
            invoiceItemRepository.save(item);

            subtotal = subtotal.add(gross);
            totalDiscount = totalDiscount.add(disc);
            totalCgst = totalCgst.add(cgst);
            totalSgst = totalSgst.add(sgst);
        }

        BigDecimal grandTotal = subtotal.subtract(totalDiscount).add(totalCgst).add(totalSgst).max(BigDecimal.ZERO);
        BigDecimal payerShare = req.payerShareAmount() != null
                ? req.payerShareAmount().min(grandTotal).max(BigDecimal.ZERO)
                : BigDecimal.ZERO;

        inv.setSubtotalAmount(subtotal);
        inv.setDiscountAmount(totalDiscount);
        inv.setCgstAmount(totalCgst);
        inv.setSgstAmount(totalSgst);
        inv.setTotalAmount(grandTotal);
        inv.setPayerPayableAmount(payerShare);
        inv.setPatientPayableAmount(grandTotal.subtract(payerShare));
        inv = invoiceRepository.saveAndFlush(inv);

        auditService.logForCurrentActor(PhiAction.CREATE, "INVOICE", inv.getPublicId(), patient.getId(), null);
        return toInvoiceDto(orgId, invoiceRepository.findById(inv.getId()).orElseThrow());
    }

    @Transactional
    public InvoiceDto finalizeInvoice(String invoicePublicId) {
        Long orgId = TenantContext.requireOrgId();
        Long actorId = TenantContext.requireUserId();
        Invoice inv = requireInvoice(orgId, invoicePublicId);

        if (inv.getStatus() != Invoice.Status.DRAFT) {
            return toInvoiceDto(orgId, inv);
        }

        Branch branch = branchRepository.findById(inv.getBranchId()).orElseThrow();
        String invNumber = nextSequentialDocNumber(branch, inv.getFinancialYear(), "INVOICE", "INV");

        inv.setInvoiceNumber(invNumber);
        inv.setStatus(inv.getPatientPayableAmount().compareTo(BigDecimal.ZERO) == 0 ? Invoice.Status.PAID : Invoice.Status.FINALIZED);
        inv.setFinalizedAt(Instant.now());
        inv.setFinalizedBy(actorId);
        inv = invoiceRepository.saveAndFlush(inv);

        auditService.logForCurrentActor(PhiAction.SIGN_LOCK, "INVOICE", inv.getPublicId(), inv.getPatientId(),
                Map.of("invoiceNumber", invNumber));
        return toInvoiceDto(orgId, invoiceRepository.findById(inv.getId()).orElseThrow());
    }

    @Transactional
    public InvoiceDto collectPayment(String invoicePublicId, CollectPaymentRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long actorId = TenantContext.requireUserId();
        Invoice inv = requireInvoice(orgId, invoicePublicId);

        if (inv.getStatus() == Invoice.Status.DRAFT) {
            inv = finalizeAndReload(inv, actorId);
        }
        if (inv.getStatus() == Invoice.Status.VOIDED_BY_CREDIT_NOTE) {
            throw new BusinessRuleException("INVOICE_VOIDED", "error.conflict", "Cannot collect payment on a voided invoice.");
        }

        Branch branch = branchRepository.findById(inv.getBranchId()).orElseThrow();
        String receiptNo = nextSequentialDocNumber(branch, inv.getFinancialYear(), "RECEIPT", "RCP");

        Payment pay = new Payment();
        pay.setOrgId(orgId);
        pay.setBranchId(inv.getBranchId());
        pay.setInvoiceId(inv.getId());
        pay.setPatientId(inv.getPatientId());
        pay.setReceiptNumber(receiptNo);
        pay.setPaymentMode(req.paymentMode());
        pay.setAmount(req.amount().setScale(2, RoundingMode.HALF_UP));
        pay.setStatus(Payment.Status.CAPTURED);
        pay.setExternalReference(req.externalReference());
        pay.setRemarks(req.remarks());
        pay.setCollectedBy(actorId);
        paymentRepository.save(pay);

        BigDecimal newPaid = inv.getPaidAmount().add(pay.getAmount());
        inv.setPaidAmount(newPaid);
        inv.setStatus(newPaid.compareTo(inv.getPatientPayableAmount()) >= 0
                ? Invoice.Status.PAID
                : Invoice.Status.PARTIALLY_PAID);
        invoiceRepository.saveAndFlush(inv);

        auditService.logForCurrentActor(PhiAction.CREATE, "PAYMENT", pay.getPublicId(), inv.getPatientId(),
                Map.of("receipt", receiptNo, "amount", pay.getAmount()));
        return toInvoiceDto(orgId, invoiceRepository.findById(inv.getId()).orElseThrow());
    }

    @Transactional
    public CreditNoteDto issueCreditNote(String invoicePublicId, CreateCreditNoteRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long actorId = TenantContext.requireUserId();
        Invoice inv = requireInvoice(orgId, invoicePublicId);

        if (inv.getStatus() == Invoice.Status.DRAFT) {
            throw new BusinessRuleException("DRAFT_INVOICE", "error.conflict", "Finalize invoice before issuing a credit note.");
        }

        Branch branch = branchRepository.findById(inv.getBranchId()).orElseThrow();
        String cnNumber = nextSequentialDocNumber(branch, inv.getFinancialYear(), "CREDIT_NOTE", "CN");

        CreditNote cn = new CreditNote();
        cn.setOrgId(orgId);
        cn.setBranchId(inv.getBranchId());
        cn.setCreditNoteNumber(cnNumber);
        cn.setOriginalInvoiceId(inv.getId());
        cn.setReason(req.reason().trim());
        cn.setRefundAmount(req.refundAmount().setScale(2, RoundingMode.HALF_UP));
        cn.setRefundMode(req.refundMode());
        cn.setIssuedBy(actorId);
        cn = creditNoteRepository.save(cn);

        inv.setStatus(Invoice.Status.VOIDED_BY_CREDIT_NOTE);
        invoiceRepository.save(inv);

        auditService.logForCurrentActor(PhiAction.SIGN_LOCK, "CREDIT_NOTE", cn.getPublicId(), inv.getPatientId(),
                Map.of("creditNoteNumber", cnNumber));
        return new CreditNoteDto(cn.getPublicId(), cn.getCreditNoteNumber(), cn.getReason(), cn.getRefundAmount(), cn.getRefundMode(), cn.getIssuedAt());
    }

    @Transactional(readOnly = true)
    public List<InvoiceDto> listInvoices() {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        return invoiceRepository.findTop50ByOrgIdAndBranchIdOrderByCreatedAtDesc(orgId, branchId).stream()
                .map(inv -> toInvoiceDto(orgId, inv))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<GstSummaryRow> getGstSummary() {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        return jdbcTemplate.query("""
                SELECT ii.sac_hsn_code, ii.gst_rate,
                       SUM(ii.taxable_amount) AS taxable_value,
                       SUM(ii.cgst_amount) AS cgst_amount,
                       SUM(ii.sgst_amount) AS sgst_amount,
                       SUM(ii.line_total) AS total_value
                FROM invoice_items ii
                JOIN invoices i ON i.id = ii.invoice_id
                WHERE i.org_id = ? AND i.branch_id = ? AND i.status NOT IN ('DRAFT','VOIDED_BY_CREDIT_NOTE')
                GROUP BY ii.sac_hsn_code, ii.gst_rate
                ORDER BY ii.sac_hsn_code ASC
                """,
                (rs, rowNum) -> new GstSummaryRow(
                        rs.getString("sac_hsn_code"),
                        rs.getBigDecimal("gst_rate"),
                        rs.getBigDecimal("taxable_value"),
                        rs.getBigDecimal("cgst_amount"),
                        rs.getBigDecimal("sgst_amount"),
                        rs.getBigDecimal("total_value")
                ),
                orgId, branchId);
    }

    @Transactional(readOnly = true)
    @AuditPhi(action = PhiAction.PDF_DOWNLOAD, resourceType = "INVOICE", resourceIdParam = "invoicePublicId")
    public byte[] generateInvoicePdf(String invoicePublicId) {
        Long orgId = TenantContext.requireOrgId();
        Invoice inv = requireInvoice(orgId, invoicePublicId);
        InvoiceDto dto = toInvoiceDto(orgId, inv);
        Patient patient = patientService.requireEntityById(orgId, inv.getPatientId());
        Branch branch = branchRepository.findById(inv.getBranchId()).orElseThrow();

        String dateIst = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")
                .withZone(ZoneId.of("Asia/Kolkata"))
                .format(inv.getFinalizedAt() != null ? inv.getFinalizedAt() : inv.getCreatedAt());

        return pdfGeneratorService.renderTemplate("invoice", Map.of(
                "branch", branch,
                "invoice", dto,
                "patient", patient,
                "dateIst", dateIst
        ), Locale.ENGLISH);
    }

    private Invoice finalizeAndReload(Invoice inv, Long actorId) {
        Branch branch = branchRepository.findById(inv.getBranchId()).orElseThrow();
        inv.setInvoiceNumber(nextSequentialDocNumber(branch, inv.getFinancialYear(), "INVOICE", "INV"));
        inv.setStatus(Invoice.Status.FINALIZED);
        inv.setFinalizedAt(Instant.now());
        inv.setFinalizedBy(actorId);
        return invoiceRepository.saveAndFlush(inv);
    }

    private BigDecimal resolveTariffRate(Long orgId, Long tariffId, ServiceCatalog svc) {
        if (tariffId == null) {
            return svc.getBasePrice();
        }
        List<BigDecimal> rates = jdbcTemplate.queryForList(
                "SELECT rate FROM service_tariff_rates WHERE org_id = ? AND tariff_id = ? AND service_id = ? AND effective_from <= CURRENT_DATE() AND (effective_to IS NULL OR effective_to >= CURRENT_DATE()) ORDER BY effective_from DESC LIMIT 1",
                BigDecimal.class, orgId, tariffId, svc.getId());
        return rates.isEmpty() ? svc.getBasePrice() : rates.get(0);
    }

    private String nextSequentialDocNumber(Branch branch, String fy, String docType, String shortPrefix) {
        jdbcTemplate.update(
                "INSERT INTO invoice_sequences (branch_id, financial_year, doc_type, last_val) VALUES (?, ?, ?, 0) ON DUPLICATE KEY UPDATE branch_id = branch_id",
                branch.getId(), fy, docType);
        Long current = jdbcTemplate.queryForObject(
                "SELECT last_val FROM invoice_sequences WHERE branch_id = ? AND financial_year = ? AND doc_type = ? FOR UPDATE",
                Long.class, branch.getId(), fy, docType);
        long next = (current != null ? current : 0L) + 1L;
        jdbcTemplate.update(
                "UPDATE invoice_sequences SET last_val = ? WHERE branch_id = ? AND financial_year = ? AND doc_type = ?",
                next, branch.getId(), fy, docType);
        return String.format("FY%s/%s/%s/%06d", fy, branch.getCode(), shortPrefix, next);
    }

    private Invoice requireInvoice(Long orgId, String publicId) {
        return invoiceRepository.findByOrgIdAndPublicId(orgId, publicId)
                .orElseThrow(() -> new ResourceNotFoundException("INVOICE_NOT_FOUND", "Invoice not found"));
    }

    private InvoiceDto toInvoiceDto(Long orgId, Invoice inv) {
        Patient p = patientService.requireEntityById(orgId, inv.getPatientId());
        List<InvoiceItemDto> items = invoiceItemRepository.findByOrgIdAndInvoiceId(orgId, inv.getId()).stream()
                .map(i -> new InvoiceItemDto(i.getId(), i.getItemType(), i.getDescription(), i.getSacHsnCode(),
                        i.getQuantity(), i.getUnitPrice(), i.getDiscountAmount(), i.getTaxableAmount(),
                        i.getGstRate(), i.getCgstAmount(), i.getSgstAmount(), i.getLineTotal()))
                .toList();
        List<PaymentDto> payments = paymentRepository.findByOrgIdAndInvoiceIdOrderByPaidAtDesc(orgId, inv.getId()).stream()
                .map(pay -> new PaymentDto(pay.getPublicId(), pay.getReceiptNumber(), pay.getPaymentMode(),
                        pay.getAmount(), pay.getStatus(), pay.getExternalReference(), pay.getPaidAt()))
                .toList();

        BigDecimal due = inv.getBalanceDue() != null
                ? inv.getBalanceDue()
                : inv.getPatientPayableAmount().subtract(inv.getPaidAmount()).max(BigDecimal.ZERO);

        return new InvoiceDto(
                inv.getPublicId(), inv.getInvoiceNumber(), inv.getFinancialYear(),
                p.getPublicId(), p.getUhid(), p.getFullName(),
                inv.getInvoiceType(), inv.getStatus(),
                inv.getSubtotalAmount(), inv.getDiscountAmount(), inv.getCgstAmount(), inv.getSgstAmount(),
                inv.getTotalAmount(), inv.getPatientPayableAmount(), inv.getPayerPayableAmount(),
                inv.getPaidAmount(), due, inv.getFinalizedAt(), inv.getCreatedAt(), items, payments
        );
    }
}
