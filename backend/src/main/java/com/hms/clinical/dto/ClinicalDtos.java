package com.hms.clinical.dto;

import com.hms.clinical.domain.Bed;
import com.hms.clinical.domain.DischargeSummary;
import com.hms.clinical.domain.Encounter;
import com.hms.clinical.domain.EncounterDiagnosis;
import com.hms.clinical.domain.IpdAdmission;
import com.hms.clinical.domain.NursingNote;
import com.hms.clinical.domain.Prescription;
import com.hms.clinical.domain.PrescriptionItem;
import com.hms.clinical.domain.Ward;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class ClinicalDtos {

    private ClinicalDtos() {}

    public record Icd10Dto(String code, String shortDescription, String chapter) {}

    public record StartEncounterRequest(
            @NotBlank String patientPublicId,
            @NotBlank String doctorPublicId,
            String appointmentPublicId,
            @NotNull Encounter.EncounterType encounterType,
            boolean mlc,
            String mlcNumber
    ) {}

    public record RecordVitalsRequest(
            Integer systolicBp,
            Integer diastolicBp,
            Integer pulseBpm,
            BigDecimal temperatureCelsius,
            Integer spo2Percent,
            Integer respiratoryRate,
            BigDecimal weightKg,
            BigDecimal heightCm,
            Integer bloodGlucoseMgdl,
            String notes
    ) {}

    public record VitalsDto(
            Long id,
            Integer systolicBp,
            Integer diastolicBp,
            Integer pulseBpm,
            BigDecimal temperatureCelsius,
            Integer spo2Percent,
            BigDecimal weightKg,
            BigDecimal heightCm,
            BigDecimal bmi,
            Integer bloodGlucoseMgdl,
            Instant recordedAt
    ) {}

    public record DiagnosisItemRequest(
            String icd10Code,
            @NotBlank String diagnosisText,
            @NotNull EncounterDiagnosis.DiagnosisType diagnosisType
    ) {}

    public record UpdateClinicalNotesRequest(
            String chiefComplaints,
            String historyOfPresentIllness,
            String clinicalExamination,
            String clinicalNotes,
            String advice,
            LocalDate followupDate,
            @Valid List<DiagnosisItemRequest> diagnoses
    ) {}

    public record PrescriptionItemRequest(
            Long drugId,
            @NotBlank String drugNameDisplay,
            @NotBlank String dosage,
            @NotBlank String frequency,
            @NotNull PrescriptionItem.Route route,
            @NotNull PrescriptionItem.Timing timing,
            int durationDays,
            @NotNull BigDecimal quantityPrescribed,
            String instructions
    ) {}

    public record UpsertPrescriptionRequest(
            String generalInstructions,
            @NotEmpty @Valid List<PrescriptionItemRequest> items
    ) {}

    public record AddendumRequest(@NotBlank String reason, @NotBlank String addendumText) {}

    public record AddendumDto(Long id, String reason, String addendumText, Instant createdAt) {}

    public record PrescriptionItemDto(
            Long id,
            Long drugId,
            String drugNameDisplay,
            String dosage,
            String frequency,
            PrescriptionItem.Route route,
            PrescriptionItem.Timing timing,
            int durationDays,
            BigDecimal quantityPrescribed,
            String instructions
    ) {}

    public record PrescriptionDto(
            String publicId,
            String rxNumber,
            Prescription.Status status,
            String generalInstructions,
            Instant signedAt,
            List<PrescriptionItemDto> items
    ) {}

    public record EncounterDetailDto(
            String publicId,
            String patientPublicId,
            String patientUhid,
            String patientName,
            String doctorPublicId,
            String doctorName,
            Encounter.EncounterType encounterType,
            Encounter.Status status,
            boolean mlc,
            String mlcNumber,
            String chiefComplaints,
            String historyOfPresentIllness,
            String clinicalExamination,
            String clinicalNotes,
            String advice,
            LocalDate followupDate,
            Instant startedAt,
            Instant signedAt,
            List<VitalsDto> vitals,
            List<DiagnosisItemRequest> diagnoses,
            PrescriptionDto prescription,
            List<AddendumDto> addendums
    ) {}

    public record WardDto(
            String publicId,
            String code,
            String name,
            Ward.WardType wardType,
            String floorLabel,
            BigDecimal dailyBedCharge,
            boolean icu
    ) {}

    public record BedBoardItemDto(
            String publicId,
            String wardPublicId,
            String wardName,
            Ward.WardType wardType,
            String bedNumber,
            Bed.Status status,
            BigDecimal dailyBedCharge,
            String activeAdmissionPublicId,
            String activePatientName,
            String activePatientUhid
    ) {}

    public record AdmitPatientRequest(
            @NotBlank String patientPublicId,
            @NotBlank String doctorPublicId,
            @NotBlank String bedPublicId,
            @NotNull IpdAdmission.AdmissionType admissionType,
            @NotNull IpdAdmission.PayerType payerType,
            boolean mlc,
            String provisionalDiagnosis
    ) {}

    public record AdmissionDto(
            String publicId,
            String admissionNumber,
            String patientPublicId,
            String patientUhid,
            String patientName,
            String doctorName,
            String wardName,
            String bedNumber,
            IpdAdmission.Status status,
            IpdAdmission.PayerType payerType,
            boolean mlc,
            String provisionalDiagnosis,
            Instant admittedAt,
            Instant dischargedAt
    ) {}

    public record NursingNoteRequest(@NotNull NursingNote.Shift shift, @NotBlank String noteText) {}

    public record NursingNoteDto(Long id, NursingNote.Shift shift, String noteText, Instant recordedAt) {}

    public record DischargeRequest(
            @NotNull DischargeSummary.DischargeCondition dischargeCondition,
            @NotBlank String finalDiagnosis,
            @NotBlank String hospitalCourse,
            String dischargeMedicationsText,
            String followupInstructions
    ) {}
}
