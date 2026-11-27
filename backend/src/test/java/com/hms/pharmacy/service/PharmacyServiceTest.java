package com.hms.pharmacy.service;

import com.hms.pharmacy.domain.Drug;
import com.hms.pharmacy.domain.DrugBatch;
import com.hms.pharmacy.domain.PharmacyDispense;
import com.hms.pharmacy.dto.PharmacyDtos;
import com.hms.pharmacy.repository.DrugBatchRepository;
import com.hms.pharmacy.repository.DrugRepository;
import com.hms.pharmacy.repository.PharmacyDispenseItemRepository;
import com.hms.pharmacy.repository.PharmacyDispenseRepository;
import com.hms.pharmacy.repository.StockMovementRepository;
import com.hms.patient.service.PatientService;
import com.hms.shared.audit.PhiAuditService;
import com.hms.shared.context.CurrentUser;
import com.hms.shared.context.TenantContext;
import com.hms.shared.exception.BusinessRuleException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PharmacyServiceTest {

    @Mock private DrugRepository drugRepository;
    @Mock private DrugBatchRepository batchRepository;
    @Mock private PharmacyDispenseRepository dispenseRepository;
    @Mock private PharmacyDispenseItemRepository dispenseItemRepository;
    @Mock private StockMovementRepository movementRepository;
    @Mock private PatientService patientService;
    @Mock private PhiAuditService auditService;

    @InjectMocks
    private PharmacyService pharmacyService;

    @BeforeEach
    void setContext() {
        TenantContext.setCurrentUser(new CurrentUser(1L, UUID.randomUUID(), 1L, 10L, Set.of(10L), Set.of("PHARMACIST"), Set.of(), "en"));
    }

    @AfterEach
    void clearContext() {
        TenantContext.clear();
    }

    @Test
    void dispenseFefoShouldSplitAcrossEarliestExpiringBatchesFirst() {
        Drug drug = new Drug();
        drug.setId(5L);
        drug.setPublicId("drug-uuid");
        drug.setBrandName("Dolo 650");
        drug.setScheduleCategory(Drug.ScheduleCategory.OTC);

        DrugBatch earlyBatch = new DrugBatch();
        earlyBatch.setId(101L);
        earlyBatch.setBatchNumber("EARLY-01");
        earlyBatch.setExpiryDate(LocalDate.now().plusDays(30));
        earlyBatch.setMrp(new BigDecimal("3.00"));
        earlyBatch.setSellingPrice(new BigDecimal("3.00"));
        earlyBatch.setGstRate(new BigDecimal("12.00"));
        earlyBatch.setQtyAvailable(4);

        DrugBatch laterBatch = new DrugBatch();
        laterBatch.setId(102L);
        laterBatch.setBatchNumber("LATER-02");
        laterBatch.setExpiryDate(LocalDate.now().plusDays(180));
        laterBatch.setMrp(new BigDecimal("3.00"));
        laterBatch.setSellingPrice(new BigDecimal("3.00"));
        laterBatch.setGstRate(new BigDecimal("12.00"));
        laterBatch.setQtyAvailable(10);

        when(dispenseRepository.save(any())).thenAnswer(inv -> {
            PharmacyDispense d = inv.getArgument(0);
            d.setId(99L);
            return d;
        });
        when(drugRepository.findByOrgIdAndPublicIdAndDeletedAtIsNull(1L, "drug-uuid")).thenReturn(Optional.of(drug));
        when(batchRepository.findByOrgIdAndBranchIdAndDrugIdAndQtyAvailableGreaterThanAndExpiryDateAfterOrderByExpiryDateAsc(
                eq(1L), eq(10L), eq(5L), eq(0), any(LocalDate.class)))
                .thenReturn(List.of(earlyBatch, laterBatch));
        when(batchRepository.decrementStockAtomically(any(), eq(1L), anyInt())).thenReturn(1);

        var res = pharmacyService.dispenseFefo(new PharmacyDtos.DispenseRequest(
                null, "Walk-in", null, List.of(new PharmacyDtos.DispenseItemRequest("drug-uuid", 6))));

        assertThat(res.allocations()).hasSize(2);
        assertThat(res.allocations().get(0).batchNumber()).isEqualTo("EARLY-01");
        assertThat(res.allocations().get(0).quantity()).isEqualTo(4);
        assertThat(res.allocations().get(1).batchNumber()).isEqualTo("LATER-02");
        assertThat(res.allocations().get(1).quantity()).isEqualTo(2);
        assertThat(res.grandTotal()).isEqualByComparingTo("18.00");
    }

    @Test
    void scheduleH1DrugWithoutDoctorNameShouldBeRejected() {
        Drug h1Drug = new Drug();
        h1Drug.setId(6L);
        h1Drug.setPublicId("aug-uuid");
        h1Drug.setBrandName("Augmentin 625");
        h1Drug.setScheduleCategory(Drug.ScheduleCategory.H1);

        when(dispenseRepository.save(any())).thenAnswer(inv -> {
            PharmacyDispense d = inv.getArgument(0);
            d.setId(100L);
            return d;
        });
        when(drugRepository.findByOrgIdAndPublicIdAndDeletedAtIsNull(1L, "aug-uuid")).thenReturn(Optional.of(h1Drug));

        assertThatThrownBy(() -> pharmacyService.dispenseFefo(new PharmacyDtos.DispenseRequest(
                null, "Walk-in", "", List.of(new PharmacyDtos.DispenseItemRequest("aug-uuid", 2)))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Schedule H1/X");
    }
}
