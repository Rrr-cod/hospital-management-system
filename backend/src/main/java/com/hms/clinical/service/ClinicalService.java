package com.hms.clinical.service;

import com.hms.appointment.domain.Appointment;
import com.hms.appointment.domain.DoctorProfile;
import com.hms.appointment.service.AppointmentService;
import com.hms.clinical.domain.*;
import com.hms.clinical.dto.ClinicalDtos.*;
import com.hms.clinical.repository.*;
import com.hms.patient.domain.Patient;
import com.hms.patient.service.PatientService;
import com.hms.shared.audit.AuditPhi;
import com.hms.shared.audit.PhiAction;
import com.hms.shared.audit.PhiAuditService;
import com.hms.shared.context.TenantContext;
import com.hms.shared.exception.BusinessRuleException;
import com.hms.shared.exception.ConflictException;
import com.hms.shared.exception.ResourceNotFoundException;
import com.hms.shared.pdf.PdfGeneratorService;
import com.hms.shared.util.FinancialYearUtil;
import com.hms.tenant.domain.Branch;
import com.hms.tenant.repository.BranchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ClinicalService {

    private final Icd10CodeRepository icd10Repository;
    private final EncounterRepository encounterRepository;
    private final PatientVitalsRepository vitalsRepository;
    private final EncounterDiagnosisRepository diagnosisRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionItemRepository prescriptionItemRepository;
    private final ClinicalAddendumRepository addendumRepository;
    private final WardRepository wardRepository;
    private final BedRepository bedRepository;
    private final IpdAdmissionRepository admissionRepository;
    private final BedTransferRepository bedTransferRepository;
    private final NursingNoteRepository nursingNoteRepository;
    private final DischargeSummaryRepository dischargeSummaryRepository;
    private final PatientService patientService;
    private final AppointmentService appointmentService;
    private final BranchRepository branchRepository;
    private final PdfGeneratorService pdfGeneratorService;
    private final PhiAuditService auditService;

    @Transactional(readOnly = true)
    public List<Icd10Dto> searchIcd10(String query) {
        String q = query != null ? query.trim() : "";
        return icd10Repository.search(q, PageRequest.of(0, 20)).stream()
                .map(c -> new Icd10Dto(c.getCode(), c.getShortDescription(), c.getChapter()))
                .toList();
    }

    @Transactional
    public EncounterDetailDto startEncounter(StartEncounterRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();

        Patient patient = patientService.requireEntityByPublicId(orgId, req.patientPublicId());
        DoctorProfile doctor = appointmentService.requireDoctorByPublicId(orgId, req.doctorPublicId());

        Long appointmentId = null;
        if (req.appointmentPublicId() != null && !req.appointmentPublicId().isBlank()) {
            Appointment appt = appointmentService.requireAppointmentByPublicId(orgId, req.appointmentPublicId());
            var existing = encounterRepository.findByOrgIdAndAppointmentId(orgId, appt.getId());
            if (existing.isPresent()) {
                return buildDetail(orgId, existing.get());
            }
            appointmentId = appt.getId();
        }

        Encounter enc = new Encounter();
        enc.setOrgId(orgId);
        enc.setBranchId(branchId);
        enc.setPatientId(patient.getId());
        enc.setDoctorId(doctor.getId());
        enc.setAppointmentId(appointmentId);
        enc.setEncounterType(req.encounterType());
        enc.setMlc(req.mlc());
        enc.setMlcNumber(req.mlcNumber());
        enc = encounterRepository.save(enc);

        auditService.logForCurrentActor(PhiAction.CREATE, "ENCOUNTER", enc.getPublicId(), patient.getId(), Map.of("type", req.encounterType().name()));
        return buildDetail(orgId, enc);
    }

    @Transactional(readOnly = true)
    public List<EncounterDetailDto> listEncounters(String patientPublicId) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        List<Encounter> list;
        if (patientPublicId != null && !patientPublicId.isBlank()) {
            Patient p = patientService.requireEntityByPublicId(orgId, patientPublicId);
            list = encounterRepository.findByOrgIdAndPatientIdOrderByStartedAtDesc(orgId, p.getId());
        } else {
            list = encounterRepository.findByOrgIdAndBranchIdOrderByStartedAtDesc(orgId, branchId);
        }
        return list.stream().limit(30).map(e -> buildDetail(orgId, e)).toList();
    }

    @Transactional(readOnly = true)
    @AuditPhi(action = PhiAction.PHI_VIEW, resourceType = "ENCOUNTER", resourceIdParam = "publicId")
    public EncounterDetailDto getEncounter(String publicId) {
        Long orgId = TenantContext.requireOrgId();
        Encounter enc = requireEncounter(orgId, publicId);
        return buildDetail(orgId, enc);
    }

    @Transactional
    public VitalsDto recordVitals(String encounterPublicId, RecordVitalsRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long actorId = TenantContext.requireUserId();
        Encounter enc = requireEncounter(orgId, encounterPublicId);

        PatientVitals v = new PatientVitals();
        v.setOrgId(orgId);
        v.setPatientId(enc.getPatientId());
        v.setEncounterId(enc.getId());
        v.setRecordedBy(actorId);
        v.setSystolicBp(req.systolicBp());
        v.setDiastolicBp(req.diastolicBp());
        v.setPulseBpm(req.pulseBpm());
        v.setTemperatureCelsius(req.temperatureCelsius());
        v.setSpo2Percent(req.spo2Percent());
        v.setRespiratoryRate(req.respiratoryRate());
        v.setWeightKg(req.weightKg());
        v.setHeightCm(req.heightCm());
        v.setBloodGlucoseMgdl(req.bloodGlucoseMgdl());
        v.setNotes(req.notes());
        v = vitalsRepository.saveAndFlush(v);

        return new VitalsDto(v.getId(), v.getSystolicBp(), v.getDiastolicBp(), v.getPulseBpm(),
                v.getTemperatureCelsius(), v.getSpo2Percent(), v.getWeightKg(), v.getHeightCm(),
                v.getBmi(), v.getBloodGlucoseMgdl(), v.getRecordedAt());
    }

    @Transactional
    public EncounterDetailDto updateClinicalNotes(String encounterPublicId, UpdateClinicalNotesRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Encounter enc = requireEncounter(orgId, encounterPublicId);
        if (enc.getStatus() == Encounter.Status.SIGNED_LOCKED) {
            throw new BusinessRuleException("ENCOUNTER_LOCKED", "error.conflict",
                    "Signed encounters cannot be modified directly. Add an addendum instead.");
        }

        enc.setChiefComplaints(req.chiefComplaints());
        enc.setHistoryOfPresentIllness(req.historyOfPresentIllness());
        enc.setClinicalExamination(req.clinicalExamination());
        enc.setClinicalNotes(req.clinicalNotes());
        enc.setAdvice(req.advice());
        enc.setFollowupDate(req.followupDate());
        encounterRepository.save(enc);

        if (req.diagnoses() != null) {
            diagnosisRepository.deleteByOrgIdAndEncounterId(orgId, enc.getId());
            for (DiagnosisItemRequest d : req.diagnoses()) {
                EncounterDiagnosis ed = new EncounterDiagnosis();
                ed.setOrgId(orgId);
                ed.setEncounterId(enc.getId());
                ed.setIcd10Code(d.icd10Code());
                ed.setDiagnosisText(d.diagnosisText());
                ed.setDiagnosisType(d.diagnosisType());
                diagnosisRepository.save(ed);
            }
        }
        return buildDetail(orgId, enc);
    }

    @Transactional
    public PrescriptionDto upsertPrescription(String encounterPublicId, UpsertPrescriptionRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        Encounter enc = requireEncounter(orgId, encounterPublicId);
        if (enc.getStatus() == Encounter.Status.SIGNED_LOCKED) {
            throw new BusinessRuleException("ENCOUNTER_LOCKED", "error.conflict", "Encounter is signed and locked.");
        }

        Prescription rx = prescriptionRepository.findByOrgIdAndEncounterId(orgId, enc.getId()).orElseGet(() -> {
            Prescription fresh = new Prescription();
            fresh.setOrgId(orgId);
            fresh.setBranchId(branchId);
            fresh.setEncounterId(enc.getId());
            fresh.setPatientId(enc.getPatientId());
            fresh.setDoctorId(enc.getDoctorId());
            fresh.setRxNumber("RX-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
            return fresh;
        });

        rx.setGeneralInstructions(req.generalInstructions());
        rx = prescriptionRepository.save(rx);

        prescriptionItemRepository.deleteByOrgIdAndPrescriptionId(orgId, rx.getId());
        for (PrescriptionItemRequest itemReq : req.items()) {
            PrescriptionItem item = new PrescriptionItem();
            item.setOrgId(orgId);
            item.setPrescriptionId(rx.getId());
            item.setDrugId(itemReq.drugId());
            item.setDrugNameDisplay(itemReq.drugNameDisplay());
            item.setDosage(itemReq.dosage());
            item.setFrequency(itemReq.frequency());
            item.setRoute(itemReq.route());
            item.setTiming(itemReq.timing());
            item.setDurationDays(itemReq.durationDays());
            item.setQuantityPrescribed(itemReq.quantityPrescribed());
            item.setInstructions(itemReq.instructions());
            prescriptionItemRepository.save(item);
        }
        return toPrescriptionDto(orgId, rx);
    }

    @Transactional
    public EncounterDetailDto signAndLock(String encounterPublicId) {
        Long orgId = TenantContext.requireOrgId();
        Long actorId = TenantContext.requireUserId();
        Encounter enc = requireEncounter(orgId, encounterPublicId);

        if (enc.getStatus() == Encounter.Status.SIGNED_LOCKED) {
            return buildDetail(orgId, enc);
        }

        Instant now = Instant.now();
        enc.setStatus(Encounter.Status.SIGNED_LOCKED);
        enc.setSignedAt(now);
        enc.setSignedBy(actorId);
        enc.setEndedAt(now);
        encounterRepository.save(enc);

        prescriptionRepository.findByOrgIdAndEncounterId(orgId, enc.getId()).ifPresent(rx -> {
            rx.setStatus(Prescription.Status.SIGNED);
            rx.setSignedAt(now);
            prescriptionRepository.save(rx);
        });

        auditService.logForCurrentActor(PhiAction.SIGN_LOCK, "ENCOUNTER", enc.getPublicId(), enc.getPatientId(), null);
        return buildDetail(orgId, enc);
    }

    @Transactional
    public AddendumDto addAddendum(String encounterPublicId, AddendumRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long actorId = TenantContext.requireUserId();
        Encounter enc = requireEncounter(orgId, encounterPublicId);

        ClinicalAddendum add = new ClinicalAddendum();
        add.setOrgId(orgId);
        add.setEncounterId(enc.getId());
        add.setAuthorUserId(actorId);
        add.setReason(req.reason().trim());
        add.setAddendumText(req.addendumText().trim());
        add = addendumRepository.save(add);

        auditService.logForCurrentActor(PhiAction.UPDATE, "ENCOUNTER_ADDENDUM", enc.getPublicId(), enc.getPatientId(),
                Map.of("reason", add.getReason()));
        return new AddendumDto(add.getId(), add.getReason(), add.getAddendumText(), add.getCreatedAt());
    }

    @Transactional(readOnly = true)
    @AuditPhi(action = PhiAction.PDF_DOWNLOAD, resourceType = "PRESCRIPTION", resourceIdParam = "rxPublicId")
    public byte[] generatePrescriptionPdf(String rxPublicId) {
        Long orgId = TenantContext.requireOrgId();
        Prescription rx = prescriptionRepository.findByOrgIdAndPublicId(orgId, rxPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("RX_NOT_FOUND", "Prescription not found"));
        Encounter enc = encounterRepository.findById(rx.getEncounterId()).orElseThrow();
        Patient patient = patientService.requireEntityById(orgId, rx.getPatientId());
        DoctorProfile doctor = appointmentService.requireDoctorById(rx.getDoctorId());
        Branch branch = branchRepository.findById(rx.getBranchId()).orElseThrow();
        List<PrescriptionItem> items = prescriptionItemRepository.findByOrgIdAndPrescriptionId(orgId, rx.getId());
        List<EncounterDiagnosis> diagnoses = diagnosisRepository.findByOrgIdAndEncounterId(orgId, enc.getId());

        String dateIst = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")
                .withZone(ZoneId.of("Asia/Kolkata"))
                .format(rx.getSignedAt() != null ? rx.getSignedAt() : rx.getCreatedAt());

        return pdfGeneratorService.renderTemplate("prescription", Map.of(
                "branch", branch,
                "rx", rx,
                "patient", patient,
                "ageDisplay", patientService.computeAgeDisplay(patient),
                "doctorName", appointmentService.resolveDoctorName(doctor),
                "doctor", doctor,
                "dateIst", dateIst,
                "diagnoses", diagnoses,
                "items", items
        ), Locale.ENGLISH);
    }

    // --- IPD & WARD/BED MANAGEMENT ---

    @Transactional(readOnly = true)
    public List<WardDto> listWards() {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        return wardRepository.findByOrgIdAndBranchIdAndActiveTrueOrderByNameAsc(orgId, branchId).stream()
                .map(w -> new WardDto(w.getPublicId(), w.getCode(), w.getName(), w.getWardType(), w.getFloorLabel(), w.getDailyBedCharge(), w.isIcu()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BedBoardItemDto> getBedBoard() {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        Map<Long, Ward> wardMap = wardRepository.findByOrgIdAndBranchIdAndActiveTrueOrderByNameAsc(orgId, branchId)
                .stream().collect(java.util.stream.Collectors.toMap(Ward::getId, w -> w));

        Map<Long, IpdAdmission> activeAdmByBed = admissionRepository.findByOrgIdAndBranchIdOrderByAdmittedAtDesc(orgId, branchId)
                .stream()
                .filter(a -> a.getStatus() == IpdAdmission.Status.ADMITTED && a.getCurrentBedId() != null)
                .collect(java.util.stream.Collectors.toMap(IpdAdmission::getCurrentBedId, a -> a, (a, b) -> a));

        return bedRepository.findByOrgIdAndBranchIdOrderByWardIdAscBedNumberAsc(orgId, branchId).stream()
                .map(bed -> {
                    Ward w = wardMap.get(bed.getWardId());
                    IpdAdmission adm = activeAdmByBed.get(bed.getId());
                    Patient p = adm != null ? patientService.requireEntityById(orgId, adm.getPatientId()) : null;
                    return new BedBoardItemDto(
                            bed.getPublicId(),
                            w != null ? w.getPublicId() : "",
                            w != null ? w.getName() : "Ward",
                            w != null ? w.getWardType() : Ward.WardType.GENERAL,
                            bed.getBedNumber(),
                            bed.getStatus(),
                            w != null ? w.getDailyBedCharge() : java.math.BigDecimal.ZERO,
                            adm != null ? adm.getPublicId() : null,
                            p != null ? p.getFullName() : null,
                            p != null ? p.getUhid() : null
                    );
                })
                .toList();
    }

    @Transactional
    public AdmissionDto admitPatient(AdmitPatientRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        Long actorId = TenantContext.requireUserId();

        Patient patient = patientService.requireEntityByPublicId(orgId, req.patientPublicId());
        DoctorProfile doctor = appointmentService.requireDoctorByPublicId(orgId, req.doctorPublicId());
        Bed bed = bedRepository.findByOrgIdAndPublicId(orgId, req.bedPublicId())
                .orElseThrow(() -> new ResourceNotFoundException("BED_NOT_FOUND", "Bed not found"));

        if (bed.getStatus() != Bed.Status.AVAILABLE) {
            throw new ConflictException("BED_NOT_AVAILABLE", "error.conflict", "Selected bed is currently " + bed.getStatus());
        }

        bed.setStatus(Bed.Status.OCCUPIED);
        bedRepository.save(bed);

        Encounter enc = new Encounter();
        enc.setOrgId(orgId);
        enc.setBranchId(branchId);
        enc.setPatientId(patient.getId());
        enc.setDoctorId(doctor.getId());
        enc.setEncounterType(Encounter.EncounterType.IPD);
        enc.setMlc(req.mlc());
        enc = encounterRepository.save(enc);

        IpdAdmission adm = new IpdAdmission();
        adm.setOrgId(orgId);
        adm.setBranchId(branchId);
        adm.setAdmissionNumber("IPD-" + System.currentTimeMillis() % 1_000_000);
        adm.setPatientId(patient.getId());
        adm.setEncounterId(enc.getId());
        adm.setAdmittingDoctorId(doctor.getId());
        adm.setCurrentBedId(bed.getId());
        adm.setAdmissionType(req.admissionType());
        adm.setPayerType(req.payerType());
        adm.setMlc(req.mlc());
        adm.setProvisionalDiagnosis(req.provisionalDiagnosis());
        adm.setCreatedBy(actorId);
        adm = admissionRepository.save(adm);

        BedTransfer bt = new BedTransfer();
        bt.setOrgId(orgId);
        bt.setAdmissionId(adm.getId());
        bt.setToBedId(bed.getId());
        bt.setReason("Initial IPD Admission");
        bt.setTransferredBy(actorId);
        bedTransferRepository.save(bt);

        auditService.logForCurrentActor(PhiAction.CREATE, "IPD_ADMISSION", adm.getPublicId(), patient.getId(),
                Map.of("bed", bed.getBedNumber()));
        return toAdmissionDto(orgId, adm, patient, doctor, bed);
    }

    @Transactional(readOnly = true)
    public List<AdmissionDto> listAdmissions() {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        return admissionRepository.findByOrgIdAndBranchIdOrderByAdmittedAtDesc(orgId, branchId).stream()
                .map(adm -> {
                    Patient p = patientService.requireEntityById(orgId, adm.getPatientId());
                    DoctorProfile doc = appointmentService.requireDoctorById(adm.getAdmittingDoctorId());
                    Bed bed = adm.getCurrentBedId() != null ? bedRepository.findById(adm.getCurrentBedId()).orElse(null) : null;
                    return toAdmissionDto(orgId, adm, p, doc, bed);
                })
                .toList();
    }

    @Transactional
    public NursingNoteDto addNursingNote(String admissionPublicId, NursingNoteRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long actorId = TenantContext.requireUserId();
        IpdAdmission adm = admissionRepository.findByOrgIdAndPublicId(orgId, admissionPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("ADMISSION_NOT_FOUND", "Admission not found"));

        NursingNote note = new NursingNote();
        note.setOrgId(orgId);
        note.setAdmissionId(adm.getId());
        note.setNurseUserId(actorId);
        note.setShift(req.shift());
        note.setNoteText(req.noteText().trim());
        note = nursingNoteRepository.save(note);
        return new NursingNoteDto(note.getId(), note.getShift(), note.getNoteText(), note.getRecordedAt());
    }

    @Transactional(readOnly = true)
    public List<NursingNoteDto> listNursingNotes(String admissionPublicId) {
        Long orgId = TenantContext.requireOrgId();
        IpdAdmission adm = admissionRepository.findByOrgIdAndPublicId(orgId, admissionPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("ADMISSION_NOT_FOUND", "Admission not found"));
        return nursingNoteRepository.findByOrgIdAndAdmissionIdOrderByRecordedAtDesc(orgId, adm.getId()).stream()
                .map(n -> new NursingNoteDto(n.getId(), n.getShift(), n.getNoteText(), n.getRecordedAt()))
                .toList();
    }

    @Transactional
    public AdmissionDto dischargePatient(String admissionPublicId, DischargeRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long actorId = TenantContext.requireUserId();
        IpdAdmission adm = admissionRepository.findByOrgIdAndPublicId(orgId, admissionPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("ADMISSION_NOT_FOUND", "Admission not found"));

        if (adm.getStatus() != IpdAdmission.Status.ADMITTED) {
            throw new BusinessRuleException("NOT_ADMITTED", "error.conflict", "Patient is not currently admitted.");
        }

        Instant now = Instant.now();
        DischargeSummary summary = dischargeSummaryRepository.findByOrgIdAndAdmissionId(orgId, adm.getId())
                .orElseGet(() -> {
                    DischargeSummary s = new DischargeSummary();
                    s.setOrgId(orgId);
                    s.setAdmissionId(adm.getId());
                    return s;
                });
        summary.setDischargeCondition(req.dischargeCondition());
        summary.setFinalDiagnosis(req.finalDiagnosis());
        summary.setHospitalCourse(req.hospitalCourse());
        summary.setDischargeMedicationsText(req.dischargeMedicationsText());
        summary.setFollowupInstructions(req.followupInstructions());
        summary.setFinalized(true);
        summary.setFinalizedBy(actorId);
        summary.setFinalizedAt(now);
        dischargeSummaryRepository.save(summary);

        adm.setStatus(IpdAdmission.Status.DISCHARGED);
        adm.setDischargedAt(now);
        admissionRepository.save(adm);

        if (adm.getCurrentBedId() != null) {
            bedRepository.findById(adm.getCurrentBedId()).ifPresent(bed -> {
                bed.setStatus(Bed.Status.AVAILABLE);
                bedRepository.save(bed);
            });
            bedTransferRepository.findFirstByOrgIdAndAdmissionIdAndEndedAtIsNullOrderByStartedAtDesc(orgId, adm.getId())
                    .ifPresent(bt -> {
                        bt.setEndedAt(now);
                        bedTransferRepository.save(bt);
                    });
        }

        Patient p = patientService.requireEntityById(orgId, adm.getPatientId());
        DoctorProfile doc = appointmentService.requireDoctorById(adm.getAdmittingDoctorId());
        auditService.logForCurrentActor(PhiAction.SIGN_LOCK, "IPD_DISCHARGE", adm.getPublicId(), p.getId(), null);
        return toAdmissionDto(orgId, adm, p, doc, null);
    }

    private Encounter requireEncounter(Long orgId, String publicId) {
        return encounterRepository.findByOrgIdAndPublicId(orgId, publicId)
                .orElseThrow(() -> new ResourceNotFoundException("ENCOUNTER_NOT_FOUND", "Encounter not found"));
    }

    private EncounterDetailDto buildDetail(Long orgId, Encounter enc) {
        Patient p = patientService.requireEntityById(orgId, enc.getPatientId());
        DoctorProfile doc = appointmentService.requireDoctorById(enc.getDoctorId());
        List<VitalsDto> vitals = vitalsRepository.findByOrgIdAndEncounterIdOrderByRecordedAtDesc(orgId, enc.getId()).stream()
                .map(v -> new VitalsDto(v.getId(), v.getSystolicBp(), v.getDiastolicBp(), v.getPulseBpm(),
                        v.getTemperatureCelsius(), v.getSpo2Percent(), v.getWeightKg(), v.getHeightCm(),
                        v.getBmi(), v.getBloodGlucoseMgdl(), v.getRecordedAt()))
                .toList();
        List<DiagnosisItemRequest> diagnoses = diagnosisRepository.findByOrgIdAndEncounterId(orgId, enc.getId()).stream()
                .map(d -> new DiagnosisItemRequest(d.getIcd10Code(), d.getDiagnosisText(), d.getDiagnosisType()))
                .toList();
        PrescriptionDto rx = prescriptionRepository.findByOrgIdAndEncounterId(orgId, enc.getId())
                .map(r -> toPrescriptionDto(orgId, r)).orElse(null);
        List<AddendumDto> addendums = addendumRepository.findByOrgIdAndEncounterIdOrderByCreatedAtAsc(orgId, enc.getId()).stream()
                .map(a -> new AddendumDto(a.getId(), a.getReason(), a.getAddendumText(), a.getCreatedAt()))
                .toList();

        return new EncounterDetailDto(
                enc.getPublicId(), p.getPublicId(), p.getUhid(), p.getFullName(),
                doc.getPublicId(), appointmentService.resolveDoctorName(doc),
                enc.getEncounterType(), enc.getStatus(), enc.isMlc(), enc.getMlcNumber(),
                enc.getChiefComplaints(), enc.getHistoryOfPresentIllness(), enc.getClinicalExamination(),
                enc.getClinicalNotes(), enc.getAdvice(), enc.getFollowupDate(),
                enc.getStartedAt(), enc.getSignedAt(), vitals, diagnoses, rx, addendums
        );
    }

    private PrescriptionDto toPrescriptionDto(Long orgId, Prescription rx) {
        List<PrescriptionItemDto> items = prescriptionItemRepository.findByOrgIdAndPrescriptionId(orgId, rx.getId()).stream()
                .map(i -> new PrescriptionItemDto(i.getId(), i.getDrugId(), i.getDrugNameDisplay(), i.getDosage(),
                        i.getFrequency(), i.getRoute(), i.getTiming(), i.getDurationDays(),
                        i.getQuantityPrescribed(), i.getInstructions()))
                .toList();
        return new PrescriptionDto(rx.getPublicId(), rx.getRxNumber(), rx.getStatus(), rx.getGeneralInstructions(), rx.getSignedAt(), items);
    }

    private AdmissionDto toAdmissionDto(Long orgId, IpdAdmission adm, Patient p, DoctorProfile doc, Bed bed) {
        String wardName = bed != null ? wardRepository.findById(bed.getWardId()).map(Ward::getName).orElse("-") : "-";
        return new AdmissionDto(
                adm.getPublicId(), adm.getAdmissionNumber(), p.getPublicId(), p.getUhid(), p.getFullName(),
                appointmentService.resolveDoctorName(doc), wardName, bed != null ? bed.getBedNumber() : "-",
                adm.getStatus(), adm.getPayerType(), adm.isMlc(), adm.getProvisionalDiagnosis(),
                adm.getAdmittedAt(), adm.getDischargedAt()
        );
    }
}
