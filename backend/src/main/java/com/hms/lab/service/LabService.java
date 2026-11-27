package com.hms.lab.service;

import com.hms.appointment.service.AppointmentService;
import com.hms.lab.domain.*;
import com.hms.lab.dto.LabDtos.*;
import com.hms.lab.repository.*;
import com.hms.patient.domain.Patient;
import com.hms.patient.service.PatientService;
import com.hms.shared.audit.AuditPhi;
import com.hms.shared.audit.PhiAction;
import com.hms.shared.audit.PhiAuditService;
import com.hms.shared.context.TenantContext;
import com.hms.shared.exception.BusinessRuleException;
import com.hms.shared.exception.ResourceNotFoundException;
import com.hms.shared.outbox.OutboxPublisher;
import com.hms.shared.pdf.PdfGeneratorService;
import com.hms.tenant.domain.Branch;
import com.hms.tenant.repository.BranchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class LabService {

    private final LabTestRepository testRepository;
    private final LabTestParameterRepository parameterRepository;
    private final LabOrderRepository orderRepository;
    private final LabOrderItemRepository orderItemRepository;
    private final LabSampleRepository sampleRepository;
    private final LabResultRepository resultRepository;
    private final PatientService patientService;
    private final AppointmentService appointmentService;
    private final BranchRepository branchRepository;
    private final PdfGeneratorService pdfGeneratorService;
    private final PhiAuditService auditService;
    private final OutboxPublisher outboxPublisher;

    @Transactional(readOnly = true)
    public List<LabTestDto> listTests() {
        Long orgId = TenantContext.requireOrgId();
        return testRepository.findByOrgIdAndActiveTrueOrderByNameAsc(orgId).stream()
                .map(t -> new LabTestDto(
                        t.getPublicId(), t.getCode(), t.getName(), t.getCategory(),
                        t.getSampleType(), t.getTurnaroundHours(), t.getBasePrice(),
                        parameterRepository.findByOrgIdAndLabTestIdOrderByDisplayOrderAsc(orgId, t.getId()).stream()
                                .map(p -> new LabParameterDto(p.getId(), p.getParamCode(), p.getParamName(),
                                        p.getUnit(), p.getResultType(), p.getRefRangeMale(), p.getRefRangeFemale(),
                                        p.getCriticalLow(), p.getCriticalHigh()))
                                .toList()
                ))
                .toList();
    }

    @Transactional
    public LabOrderDto createOrder(CreateLabOrderRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        Patient patient = patientService.requireEntityByPublicId(orgId, req.patientPublicId());
        Long doctorId = (req.doctorPublicId() != null && !req.doctorPublicId().isBlank())
                ? appointmentService.requireDoctorByPublicId(orgId, req.doctorPublicId()).getId()
                : null;

        LabOrder order = new LabOrder();
        order.setOrgId(orgId);
        order.setBranchId(branchId);
        order.setOrderNumber("LAB-" + (System.currentTimeMillis() % 10_000_000));
        order.setPatientId(patient.getId());
        order.setOrderingDoctorId(doctorId);
        order.setPriority(req.priority());
        order.setClinicalNotes(req.clinicalNotes());
        order = orderRepository.save(order);

        for (String testPubId : req.testPublicIds()) {
            LabTest test = testRepository.findByOrgIdAndPublicId(orgId, testPubId)
                    .orElseThrow(() -> new ResourceNotFoundException("LAB_TEST_NOT_FOUND", "Lab test not found"));
            LabOrderItem item = new LabOrderItem();
            item.setOrgId(orgId);
            item.setLabOrderId(order.getId());
            item.setLabTestId(test.getId());
            orderItemRepository.save(item);
        }

        auditService.logForCurrentActor(PhiAction.CREATE, "LAB_ORDER", order.getPublicId(), patient.getId(),
                Map.of("orderNumber", order.getOrderNumber()));
        return toOrderDto(orgId, order);
    }

    @Transactional(readOnly = true)
    public List<LabOrderDto> listWorklist() {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        return orderRepository.findByOrgIdAndBranchIdOrderByOrderedAtDesc(orgId, branchId).stream()
                .limit(50)
                .map(o -> toOrderDto(orgId, o))
                .toList();
    }

    @Transactional
    public LabOrderItemDto collectSample(String itemPublicId, String barcode) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        Long actorId = TenantContext.requireUserId();

        LabOrderItem item = orderItemRepository.findByOrgIdAndPublicId(orgId, itemPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("LAB_ITEM_NOT_FOUND", "Lab order item not found"));

        LabSample sample = sampleRepository.findByOrgIdAndLabOrderItemId(orgId, item.getId()).orElseGet(() -> {
            LabSample s = new LabSample();
            s.setOrgId(orgId);
            s.setBranchId(branchId);
            s.setLabOrderItemId(item.getId());
            s.setCollectedBy(actorId);
            return s;
        });
        sample.setBarcode(barcode != null && !barcode.isBlank() ? barcode.trim().toUpperCase() : "SMP-" + item.getId() + "-" + (System.currentTimeMillis() % 10000));
        sample.setSampleStatus(LabSample.SampleStatus.COLLECTED);
        sample.setCollectedAt(Instant.now());
        sampleRepository.save(sample);

        item.setStatus(LabOrderItem.Status.COLLECTED);
        orderItemRepository.save(item);

        LabOrder order = orderRepository.findById(item.getLabOrderId()).orElseThrow();
        order.setStatus(LabOrder.Status.SAMPLE_COLLECTED);
        orderRepository.save(order);

        return toItemDto(orgId, item);
    }

    @Transactional
    public LabOrderItemDto enterResults(String itemPublicId, EnterResultsRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long actorId = TenantContext.requireUserId();
        LabOrderItem item = orderItemRepository.findByOrgIdAndPublicId(orgId, itemPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("LAB_ITEM_NOT_FOUND", "Lab order item not found"));

        if (item.getStatus() == LabOrderItem.Status.VERIFIED) {
            throw new BusinessRuleException("LAB_ALREADY_VERIFIED", "error.conflict", "Verified lab results cannot be overwritten.");
        }

        Map<Long, LabTestParameter> paramMap = parameterRepository
                .findByOrgIdAndLabTestIdOrderByDisplayOrderAsc(orgId, item.getLabTestId())
                .stream().collect(java.util.stream.Collectors.toMap(LabTestParameter::getId, p -> p));

        for (LabResultItemInput input : req.results()) {
            LabTestParameter param = paramMap.get(input.parameterId());
            if (param == null) {
                throw new ResourceNotFoundException("LAB_PARAM_NOT_FOUND", "Parameter not found for test");
            }
            LabResult res = resultRepository.findByOrgIdAndLabOrderItemIdAndParameterId(orgId, item.getId(), param.getId())
                    .orElseGet(() -> {
                        LabResult r = new LabResult();
                        r.setOrgId(orgId);
                        r.setLabOrderItemId(item.getId());
                        r.setParameterId(param.getId());
                        return r;
                    });
            res.setResultValue(input.resultValue().trim());
            res.setNumericValue(input.numericValue());
            res.setTechRemarks(input.techRemarks());
            res.setEnteredBy(actorId);
            res.setEnteredAt(Instant.now());
            res.setAbnormalFlag(evaluateFlag(param, input.numericValue()));
            resultRepository.save(res);
        }

        item.setStatus(LabOrderItem.Status.ENTERED);
        orderItemRepository.save(item);

        LabOrder order = orderRepository.findById(item.getLabOrderId()).orElseThrow();
        order.setStatus(LabOrder.Status.IN_PROGRESS);
        orderRepository.save(order);

        return toItemDto(orgId, item);
    }

    @Transactional
    public LabOrderItemDto verifyItem(String itemPublicId) {
        Long orgId = TenantContext.requireOrgId();
        Long actorId = TenantContext.requireUserId();
        LabOrderItem item = orderItemRepository.findByOrgIdAndPublicId(orgId, itemPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("LAB_ITEM_NOT_FOUND", "Lab order item not found"));

        item.setStatus(LabOrderItem.Status.VERIFIED);
        item.setVerifiedBy(actorId);
        item.setVerifiedAt(Instant.now());
        orderItemRepository.save(item);

        LabOrder order = orderRepository.findById(item.getLabOrderId()).orElseThrow();
        List<LabOrderItem> allItems = orderItemRepository.findByOrgIdAndLabOrderId(orgId, order.getId());
        boolean allVerified = allItems.stream().allMatch(i -> i.getStatus() == LabOrderItem.Status.VERIFIED);
        order.setStatus(allVerified ? LabOrder.Status.VERIFIED : LabOrder.Status.PARTIALLY_VERIFIED);
        orderRepository.save(order);

        auditService.logForCurrentActor(PhiAction.SIGN_LOCK, "LAB_RESULT", item.getPublicId(), order.getPatientId(), null);
        outboxPublisher.publish("LAB_ITEM", item.getPublicId(), "LAB_REPORT_READY", Map.of("orderNumber", order.getOrderNumber()));
        return toItemDto(orgId, item);
    }

    @Transactional(readOnly = true)
    @AuditPhi(action = PhiAction.PDF_DOWNLOAD, resourceType = "LAB_REPORT", resourceIdParam = "itemPublicId")
    public byte[] generateReportPdf(String itemPublicId) {
        Long orgId = TenantContext.requireOrgId();
        LabOrderItem item = orderItemRepository.findByOrgIdAndPublicId(orgId, itemPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("LAB_ITEM_NOT_FOUND", "Lab order item not found"));
        LabOrder order = orderRepository.findById(item.getLabOrderId()).orElseThrow();
        Patient patient = patientService.requireEntityById(orgId, order.getPatientId());
        Branch branch = branchRepository.findById(order.getBranchId()).orElseThrow();
        LabOrderItemDto itemDto = toItemDto(orgId, item);

        String dateIst = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")
                .withZone(ZoneId.of("Asia/Kolkata"))
                .format(item.getVerifiedAt() != null ? item.getVerifiedAt() : order.getOrderedAt());

        return pdfGeneratorService.renderTemplate("lab-report", Map.of(
                "branch", branch,
                "order", order,
                "patient", patient,
                "ageDisplay", patientService.computeAgeDisplay(patient),
                "item", itemDto,
                "dateIst", dateIst
        ), Locale.ENGLISH);
    }

    private LabResult.AbnormalFlag evaluateFlag(LabTestParameter param, BigDecimal val) {
        if (val == null) return LabResult.AbnormalFlag.NORMAL;
        if (param.getCriticalLow() != null && val.compareTo(param.getCriticalLow()) < 0) return LabResult.AbnormalFlag.CRITICAL_LOW;
        if (param.getCriticalHigh() != null && val.compareTo(param.getCriticalHigh()) > 0) return LabResult.AbnormalFlag.CRITICAL_HIGH;
        return LabResult.AbnormalFlag.NORMAL;
    }

    private LabOrderDto toOrderDto(Long orgId, LabOrder order) {
        Patient patient = patientService.requireEntityById(orgId, order.getPatientId());
        List<LabOrderItemDto> items = orderItemRepository.findByOrgIdAndLabOrderId(orgId, order.getId()).stream()
                .map(i -> toItemDto(orgId, i))
                .toList();
        return new LabOrderDto(order.getPublicId(), order.getOrderNumber(), patient.getPublicId(),
                patient.getUhid(), patient.getFullName(), order.getPriority(), order.getStatus(),
                order.getClinicalNotes(), order.getOrderedAt(), items);
    }

    private LabOrderItemDto toItemDto(Long orgId, LabOrderItem item) {
        LabTest test = testRepository.findById(item.getLabTestId()).orElseThrow();
        String barcode = sampleRepository.findByOrgIdAndLabOrderItemId(orgId, item.getId())
                .map(LabSample::getBarcode).orElse(null);
        Map<Long, LabTestParameter> paramMap = parameterRepository
                .findByOrgIdAndLabTestIdOrderByDisplayOrderAsc(orgId, test.getId())
                .stream().collect(java.util.stream.Collectors.toMap(LabTestParameter::getId, p -> p));

        List<LabResultDto> results = resultRepository.findByOrgIdAndLabOrderItemId(orgId, item.getId()).stream()
                .map(r -> {
                    LabTestParameter p = paramMap.get(r.getParameterId());
                    return new LabResultDto(
                            r.getParameterId(),
                            p != null ? p.getParamName() : "Param",
                            p != null ? p.getUnit() : "",
                            p != null ? p.getRefRangeMale() : "",
                            r.getResultValue(),
                            r.getNumericValue(),
                            r.getAbnormalFlag(),
                            r.getTechRemarks()
                    );
                })
                .toList();
        return new LabOrderItemDto(item.getPublicId(), test.getName(), test.getCode(),
                test.getSampleType(), item.getStatus(), barcode, item.getVerifiedAt(), results);
    }
}
