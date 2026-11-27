package com.hms.billing.service;

import com.hms.billing.domain.Invoice;
import com.hms.billing.domain.InvoiceItem;
import com.hms.billing.domain.ServiceCatalog;
import com.hms.billing.dto.BillingDtos;
import com.hms.billing.repository.CreditNoteRepository;
import com.hms.billing.repository.InvoiceItemRepository;
import com.hms.billing.repository.InvoiceRepository;
import com.hms.billing.repository.PayerTariffRepository;
import com.hms.billing.repository.PaymentRepository;
import com.hms.billing.repository.ServiceCatalogRepository;
import com.hms.patient.domain.Patient;
import com.hms.patient.service.PatientService;
import com.hms.shared.audit.PhiAuditService;
import com.hms.shared.context.CurrentUser;
import com.hms.shared.context.TenantContext;
import com.hms.shared.pdf.PdfGeneratorService;
import com.hms.tenant.repository.BranchRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BillingServiceTest {

    @Mock private PayerTariffRepository tariffRepository;
    @Mock private ServiceCatalogRepository serviceCatalogRepository;
    @Mock private InvoiceRepository invoiceRepository;
    @Mock private InvoiceItemRepository invoiceItemRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private CreditNoteRepository creditNoteRepository;
    @Mock private PatientService patientService;
    @Mock private BranchRepository branchRepository;
    @Mock private JdbcTemplate jdbcTemplate;
    @Mock private PdfGeneratorService pdfGeneratorService;
    @Mock private PhiAuditService auditService;

    @InjectMocks
    private BillingService billingService;

    @BeforeEach
    void setUp() {
        TenantContext.setCurrentUser(new CurrentUser(1L, UUID.randomUUID(), 1L, 10L, Set.of(10L), Set.of("ACCOUNTANT"), Set.of(), "en"));
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void createInvoiceShouldComputeGstSplitAndPayerCoPayAccurately() {
        Patient patient = new Patient();
        patient.setId(7L);
        patient.setPublicId("pat-uuid");
        patient.setUhid("SAH-PUN-2026-000001");
        patient.setFirstName("Aarti");
        patient.setLastName("Kulkarni");

        ServiceCatalog svc = new ServiceCatalog();
        svc.setId(3L);
        svc.setPublicId("svc-uuid");
        svc.setName("Cosmetic PRP");
        svc.setSacHsnCode("999722");
        svc.setBasePrice(new BigDecimal("4000.00"));
        svc.setGstRate(new BigDecimal("18.00"));

        final Invoice[] holder = new Invoice[1];

        when(patientService.requireEntityByPublicId(1L, "pat-uuid")).thenReturn(patient);
        when(patientService.requireEntityById(1L, 7L)).thenReturn(patient);
        when(serviceCatalogRepository.findByOrgIdAndPublicId(1L, "svc-uuid")).thenReturn(Optional.of(svc));
        when(invoiceRepository.save(any())).thenAnswer(i -> {
            Invoice inv = i.getArgument(0);
            inv.setId(55L);
            holder[0] = inv;
            return inv;
        });
        when(invoiceRepository.saveAndFlush(any())).thenAnswer(i -> {
            Invoice inv = i.getArgument(0);
            holder[0] = inv;
            return inv;
        });
        when(invoiceRepository.findById(55L)).thenAnswer(i -> Optional.ofNullable(holder[0]));
        when(invoiceItemRepository.findByOrgIdAndInvoiceId(1L, 55L)).thenReturn(List.of());
        when(paymentRepository.findByOrgIdAndInvoiceIdOrderByPaidAtDesc(1L, 55L)).thenReturn(List.of());

        var result = billingService.createInvoice(new BillingDtos.CreateInvoiceRequest(
                "pat-uuid",
                null,
                Invoice.InvoiceType.OPD,
                new BigDecimal("1000.00"),
                List.of(new BillingDtos.CreateInvoiceItemInput(
                        "svc-uuid", InvoiceItem.ItemType.SERVICE, null, BigDecimal.ONE, null, BigDecimal.ZERO))
        ));

        // 4000 + 18% GST (360 CGST + 360 SGST) = 4720; payer=1000 => patient=3720
        assertThat(result.subtotalAmount()).isEqualByComparingTo("4000.00");
        assertThat(result.cgstAmount()).isEqualByComparingTo("360.00");
        assertThat(result.sgstAmount()).isEqualByComparingTo("360.00");
        assertThat(result.totalAmount()).isEqualByComparingTo("4720.00");
        assertThat(result.payerPayableAmount()).isEqualByComparingTo("1000.00");
        assertThat(result.patientPayableAmount()).isEqualByComparingTo("3720.00");
    }
}
