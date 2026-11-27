package com.hms.pharmacy.service;

import com.hms.patient.domain.Patient;
import com.hms.patient.service.PatientService;
import com.hms.pharmacy.domain.*;
import com.hms.pharmacy.dto.PharmacyDtos.*;
import com.hms.pharmacy.repository.*;
import com.hms.shared.audit.PhiAction;
import com.hms.shared.audit.PhiAuditService;
import com.hms.shared.context.TenantContext;
import com.hms.shared.exception.BusinessRuleException;
import com.hms.shared.exception.ConflictException;
import com.hms.shared.exception.ResourceNotFoundException;
import com.hms.shared.util.FinancialYearUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PharmacyService {

    private final DrugRepository drugRepository;
    private final DrugBatchRepository batchRepository;
    private final PharmacyDispenseRepository dispenseRepository;
    private final PharmacyDispenseItemRepository dispenseItemRepository;
    private final StockMovementRepository movementRepository;
    private final PatientService patientService;
    private final PhiAuditService auditService;

    @Transactional(readOnly = true)
    public List<DrugDto> listDrugs(String query) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        LocalDate today = LocalDate.now(FinancialYearUtil.INDIA_ZONE);

        Map<Long, Integer> stockByDrug = batchRepository.findByOrgIdAndBranchIdOrderByExpiryDateAsc(orgId, branchId)
                .stream()
                .filter(b -> b.getExpiryDate().isAfter(today))
                .collect(Collectors.groupingBy(DrugBatch::getDrugId, Collectors.summingInt(DrugBatch::getQtyAvailable)));

        return drugRepository.searchDrugs(orgId, query != null ? query.trim() : "").stream()
                .map(d -> new DrugDto(
                        d.getId(), d.getPublicId(), d.getSku(), d.getBrandName(), d.getGenericComposition(),
                        d.getDosageForm(), d.getStrength(), d.getHsnCode(), d.getGstRate(),
                        d.getScheduleCategory(), d.getReorderLevel(),
                        stockByDrug.getOrDefault(d.getId(), 0)
                ))
                .toList();
    }

    @Transactional
    public DrugDto createDrug(CreateDrugRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Drug drug = new Drug();
        drug.setOrgId(orgId);
        drug.setSku(req.sku().trim().toUpperCase());
        drug.setBrandName(req.brandName().trim());
        drug.setGenericComposition(req.genericComposition().trim());
        drug.setDosageForm(req.dosageForm());
        drug.setStrength(req.strength());
        drug.setManufacturer(req.manufacturer());
        drug.setHsnCode(req.hsnCode().trim());
        drug.setGstRate(req.gstRate());
        drug.setScheduleCategory(req.scheduleCategory());
        drug.setReorderLevel(req.reorderLevel());
        drug.setUnitOfMeasure(req.unitOfMeasure() != null ? req.unitOfMeasure() : "TAB");
        drug = drugRepository.save(drug);
        return new DrugDto(drug.getId(), drug.getPublicId(), drug.getSku(), drug.getBrandName(),
                drug.getGenericComposition(), drug.getDosageForm(), drug.getStrength(),
                drug.getHsnCode(), drug.getGstRate(), drug.getScheduleCategory(), drug.getReorderLevel(), 0);
    }

    @Transactional
    public BatchStockDto receiveBatch(ReceiveBatchRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        Long actorId = TenantContext.requireUserId();

        Drug drug = drugRepository.findByOrgIdAndPublicIdAndDeletedAtIsNull(orgId, req.drugPublicId())
                .orElseThrow(() -> new ResourceNotFoundException("DRUG_NOT_FOUND", "Drug not found"));

        DrugBatch batch = new DrugBatch();
        batch.setOrgId(orgId);
        batch.setBranchId(branchId);
        batch.setDrugId(drug.getId());
        batch.setBatchNumber(req.batchNumber().trim().toUpperCase());
        batch.setExpiryDate(req.expiryDate());
        batch.setPurchaseRate(req.purchaseRate());
        batch.setMrp(req.mrp());
        batch.setSellingPrice(req.sellingPrice());
        batch.setGstRate(drug.getGstRate());
        batch.setQtyReceived(req.quantity());
        batch.setQtyAvailable(req.quantity());
        batch = batchRepository.save(batch);

        StockMovement sm = new StockMovement();
        sm.setOrgId(orgId);
        sm.setBranchId(branchId);
        sm.setBatchId(batch.getId());
        sm.setMovementType(StockMovement.MovementType.GRN_IN);
        sm.setQuantityDelta(req.quantity());
        sm.setBalanceAfter(req.quantity());
        sm.setReferenceType("GRN");
        sm.setReferenceId(batch.getId());
        sm.setRemarks("Direct batch GRN receipt");
        sm.setCreatedBy(actorId);
        movementRepository.save(sm);

        LocalDate warnDate = LocalDate.now(FinancialYearUtil.INDIA_ZONE).plusDays(90);
        return new BatchStockDto(batch.getPublicId(), drug.getPublicId(), drug.getBrandName(), drug.getSku(),
                drug.getScheduleCategory(), batch.getBatchNumber(), batch.getExpiryDate(),
                batch.getMrp(), batch.getSellingPrice(), batch.getGstRate(), batch.getQtyAvailable(),
                !batch.getExpiryDate().isAfter(warnDate));
    }

    @Transactional(readOnly = true)
    public List<BatchStockDto> listBatchStock() {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        LocalDate warnDate = LocalDate.now(FinancialYearUtil.INDIA_ZONE).plusDays(90);
        Map<Long, Drug> drugs = drugRepository.searchDrugs(orgId, "").stream()
                .collect(Collectors.toMap(Drug::getId, d -> d));

        return batchRepository.findByOrgIdAndBranchIdOrderByExpiryDateAsc(orgId, branchId).stream()
                .filter(b -> b.getQtyAvailable() > 0)
                .map(b -> {
                    Drug d = drugs.get(b.getDrugId());
                    return new BatchStockDto(
                            b.getPublicId(),
                            d != null ? d.getPublicId() : "",
                            d != null ? d.getBrandName() : "Drug",
                            d != null ? d.getSku() : "",
                            d != null ? d.getScheduleCategory() : Drug.ScheduleCategory.H,
                            b.getBatchNumber(),
                            b.getExpiryDate(),
                            b.getMrp(),
                            b.getSellingPrice(),
                            b.getGstRate(),
                            b.getQtyAvailable(),
                            !b.getExpiryDate().isAfter(warnDate)
                    );
                })
                .toList();
    }

    @Transactional
    public DispenseResponse dispenseFefo(DispenseRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        Long actorId = TenantContext.requireUserId();
        LocalDate today = LocalDate.now(FinancialYearUtil.INDIA_ZONE);

        Patient patient = null;
        if (req.patientPublicId() != null && !req.patientPublicId().isBlank()) {
            patient = patientService.requireEntityByPublicId(orgId, req.patientPublicId());
        }

        PharmacyDispense dispense = new PharmacyDispense();
        dispense.setOrgId(orgId);
        dispense.setBranchId(branchId);
        dispense.setDispenseNumber("DISP-" + (System.currentTimeMillis() % 10_000_000));
        dispense.setPatientId(patient != null ? patient.getId() : null);
        dispense.setWalkinCustomerName(req.walkinCustomerName());
        dispense.setPrescribingDoctorName(req.prescribingDoctorName());
        dispense.setDispensedBy(actorId);
        dispense = dispenseRepository.save(dispense);

        List<DispenseAllocationDto> allocations = new ArrayList<>();
        BigDecimal grandTotal = BigDecimal.ZERO;
        BigDecimal totalGst = BigDecimal.ZERO;

        for (DispenseItemRequest itemReq : req.items()) {
            Drug drug = drugRepository.findByOrgIdAndPublicIdAndDeletedAtIsNull(orgId, itemReq.drugPublicId())
                    .orElseThrow(() -> new ResourceNotFoundException("DRUG_NOT_FOUND", "Drug not found"));

            if ((drug.getScheduleCategory() == Drug.ScheduleCategory.H1 || drug.getScheduleCategory() == Drug.ScheduleCategory.X)
                    && (req.prescribingDoctorName() == null || req.prescribingDoctorName().isBlank())) {
                throw new BusinessRuleException("SCHEDULE_H1_DOCTOR_REQUIRED", "error.validation",
                        "Prescribing doctor name is mandatory for Schedule H1/X medicine: " + drug.getBrandName());
            }

            List<DrugBatch> batches = batchRepository
                    .findByOrgIdAndBranchIdAndDrugIdAndQtyAvailableGreaterThanAndExpiryDateAfterOrderByExpiryDateAsc(
                            orgId, branchId, drug.getId(), 0, today);

            int remaining = itemReq.quantity();
            for (DrugBatch batch : batches) {
                if (remaining <= 0) break;
                int take = Math.min(remaining, batch.getQtyAvailable());
                int updated = batchRepository.decrementStockAtomically(batch.getId(), orgId, take);
                if (updated == 0) {
                    throw new ConflictException("INSUFFICIENT_BATCH_STOCK", "error.conflict",
                            "Concurrent stock depletion for " + drug.getBrandName());
                }

                BigDecimal lineTotal = batch.getSellingPrice().multiply(BigDecimal.valueOf(take)).setScale(2, RoundingMode.HALF_UP);
                // Inclusive GST extraction: gst = total * rate / (100 + rate)
                BigDecimal divisor = BigDecimal.valueOf(100).add(batch.getGstRate());
                BigDecimal gstAmt = batch.getGstRate().compareTo(BigDecimal.ZERO) > 0
                        ? lineTotal.multiply(batch.getGstRate()).divide(divisor, 2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;

                PharmacyDispenseItem di = new PharmacyDispenseItem();
                di.setOrgId(orgId);
                di.setDispenseId(dispense.getId());
                di.setDrugId(drug.getId());
                di.setBatchId(batch.getId());
                di.setQuantity(take);
                di.setMrp(batch.getMrp());
                di.setUnitPrice(batch.getSellingPrice());
                di.setGstRate(batch.getGstRate());
                di.setGstAmount(gstAmt);
                di.setLineTotal(lineTotal);
                dispenseItemRepository.save(di);

                StockMovement sm = new StockMovement();
                sm.setOrgId(orgId);
                sm.setBranchId(branchId);
                sm.setBatchId(batch.getId());
                sm.setMovementType(StockMovement.MovementType.OPD_DISPENSE_OUT);
                sm.setQuantityDelta(-take);
                sm.setBalanceAfter(batch.getQtyAvailable() - take);
                sm.setReferenceType("DISPENSE");
                sm.setReferenceId(dispense.getId());
                sm.setCreatedBy(actorId);
                movementRepository.save(sm);

                allocations.add(new DispenseAllocationDto(
                        drug.getBrandName(), batch.getBatchNumber(), batch.getExpiryDate(),
                        take, batch.getMrp(), batch.getSellingPrice(), batch.getGstRate(), gstAmt, lineTotal
                ));
                grandTotal = grandTotal.add(lineTotal);
                totalGst = totalGst.add(gstAmt);
                remaining -= take;
            }

            if (remaining > 0) {
                throw new BusinessRuleException("INSUFFICIENT_STOCK", "error.conflict",
                        "Insufficient non-expired stock for " + drug.getBrandName() + " (short by " + remaining + ")");
            }
        }

        auditService.logForCurrentActor(PhiAction.CREATE, "PHARMACY_DISPENSE", dispense.getPublicId(),
                patient != null ? patient.getId() : null, Map.of("dispenseNumber", dispense.getDispenseNumber()));

        String displayCustomer = patient != null ? patient.getFullName()
                : (req.walkinCustomerName() != null ? req.walkinCustomerName() : "Walk-in Customer");
        return new DispenseResponse(dispense.getPublicId(), dispense.getDispenseNumber(), displayCustomer,
                dispense.getPrescribingDoctorName(), grandTotal, totalGst, dispense.getDispensedAt(), allocations);
    }

    @Transactional(readOnly = true)
    public List<ScheduleH1EntryDto> getScheduleH1Register() {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        Map<Long, Drug> drugs = drugRepository.searchDrugs(orgId, "").stream()
                .collect(Collectors.toMap(Drug::getId, d -> d));
        Map<Long, DrugBatch> batches = batchRepository.findByOrgIdAndBranchIdOrderByExpiryDateAsc(orgId, branchId).stream()
                .collect(Collectors.toMap(DrugBatch::getId, b -> b));

        List<ScheduleH1EntryDto> entries = new ArrayList<>();
        for (PharmacyDispense d : dispenseRepository.findTop50ByOrgIdAndBranchIdOrderByDispensedAtDesc(orgId, branchId)) {
            String customer = d.getPatientId() != null
                    ? patientService.requireEntityById(orgId, d.getPatientId()).getFullName()
                    : (d.getWalkinCustomerName() != null ? d.getWalkinCustomerName() : "Walk-in");
            for (PharmacyDispenseItem item : dispenseItemRepository.findByOrgIdAndDispenseId(orgId, d.getId())) {
                Drug drug = drugs.get(item.getDrugId());
                if (drug != null && (drug.getScheduleCategory() == Drug.ScheduleCategory.H1
                        || drug.getScheduleCategory() == Drug.ScheduleCategory.X
                        || drug.getScheduleCategory() == Drug.ScheduleCategory.H)) {
                    DrugBatch batch = batches.get(item.getBatchId());
                    entries.add(new ScheduleH1EntryDto(
                            d.getDispenseNumber(), d.getDispensedAt(), customer, d.getPrescribingDoctorName(),
                            drug.getBrandName(), drug.getScheduleCategory(),
                            batch != null ? batch.getBatchNumber() : "-", item.getQuantity()
                    ));
                }
            }
        }
        return entries;
    }
}
