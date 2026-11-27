package com.hms.clinical.api;

import com.hms.clinical.dto.ClinicalDtos.*;
import com.hms.clinical.service.ClinicalService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ClinicalController {

    private final ClinicalService clinicalService;

    @GetMapping("/icd10/search")
    @PreAuthorize("hasAuthority('EMR_READ')")
    public ResponseEntity<List<Icd10Dto>> searchIcd10(@RequestParam(defaultValue = "") String q) {
        return ResponseEntity.ok(clinicalService.searchIcd10(q));
    }

    @PostMapping("/encounters")
    @PreAuthorize("hasAuthority('CLINICAL_WRITE')")
    public ResponseEntity<EncounterDetailDto> startEncounter(@Valid @RequestBody StartEncounterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clinicalService.startEncounter(request));
    }

    @GetMapping("/encounters")
    @PreAuthorize("hasAuthority('EMR_READ')")
    public ResponseEntity<List<EncounterDetailDto>> listEncounters(@RequestParam(required = false) String patientPublicId) {
        return ResponseEntity.ok(clinicalService.listEncounters(patientPublicId));
    }

    @GetMapping("/encounters/{publicId}")
    @PreAuthorize("hasAuthority('EMR_READ')")
    public ResponseEntity<EncounterDetailDto> getEncounter(@PathVariable String publicId) {
        return ResponseEntity.ok(clinicalService.getEncounter(publicId));
    }

    @PostMapping("/encounters/{publicId}/vitals")
    @PreAuthorize("hasAuthority('VITALS_WRITE')")
    public ResponseEntity<VitalsDto> recordVitals(@PathVariable String publicId, @Valid @RequestBody RecordVitalsRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clinicalService.recordVitals(publicId, request));
    }

    @PutMapping("/encounters/{publicId}/clinical-notes")
    @PreAuthorize("hasAuthority('CLINICAL_WRITE')")
    public ResponseEntity<EncounterDetailDto> updateNotes(@PathVariable String publicId, @Valid @RequestBody UpdateClinicalNotesRequest request) {
        return ResponseEntity.ok(clinicalService.updateClinicalNotes(publicId, request));
    }

    @PostMapping("/encounters/{publicId}/prescriptions")
    @PreAuthorize("hasAuthority('RX_WRITE')")
    public ResponseEntity<PrescriptionDto> upsertPrescription(@PathVariable String publicId, @Valid @RequestBody UpsertPrescriptionRequest request) {
        return ResponseEntity.ok(clinicalService.upsertPrescription(publicId, request));
    }

    @PostMapping("/encounters/{publicId}/sign-lock")
    @PreAuthorize("hasAuthority('CLINICAL_SIGN')")
    public ResponseEntity<EncounterDetailDto> signAndLock(@PathVariable String publicId) {
        return ResponseEntity.ok(clinicalService.signAndLock(publicId));
    }

    @PostMapping("/encounters/{publicId}/addendums")
    @PreAuthorize("hasAuthority('CLINICAL_SIGN')")
    public ResponseEntity<AddendumDto> addAddendum(@PathVariable String publicId, @Valid @RequestBody AddendumRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clinicalService.addAddendum(publicId, request));
    }

    @GetMapping("/prescriptions/{rxPublicId}/pdf")
    @PreAuthorize("hasAuthority('EMR_READ')")
    public ResponseEntity<byte[]> downloadPrescriptionPdf(@PathVariable String rxPublicId) {
        byte[] pdf = clinicalService.generatePrescriptionPdf(rxPublicId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"prescription-" + rxPublicId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/ipd/wards")
    @PreAuthorize("hasAuthority('IPD_READ')")
    public ResponseEntity<List<WardDto>> listWards() {
        return ResponseEntity.ok(clinicalService.listWards());
    }

    @GetMapping("/ipd/beds")
    @PreAuthorize("hasAuthority('IPD_READ')")
    public ResponseEntity<List<BedBoardItemDto>> getBedBoard() {
        return ResponseEntity.ok(clinicalService.getBedBoard());
    }

    @PostMapping("/ipd/admissions")
    @PreAuthorize("hasAuthority('IPD_ADMIT')")
    public ResponseEntity<AdmissionDto> admitPatient(@Valid @RequestBody AdmitPatientRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clinicalService.admitPatient(request));
    }

    @GetMapping("/ipd/admissions")
    @PreAuthorize("hasAuthority('IPD_READ')")
    public ResponseEntity<List<AdmissionDto>> listAdmissions() {
        return ResponseEntity.ok(clinicalService.listAdmissions());
    }

    @PostMapping("/ipd/admissions/{publicId}/nursing-notes")
    @PreAuthorize("hasAuthority('NURSE_WRITE')")
    public ResponseEntity<NursingNoteDto> addNursingNote(@PathVariable String publicId, @Valid @RequestBody NursingNoteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clinicalService.addNursingNote(publicId, request));
    }

    @GetMapping("/ipd/admissions/{publicId}/nursing-notes")
    @PreAuthorize("hasAuthority('IPD_READ')")
    public ResponseEntity<List<NursingNoteDto>> listNursingNotes(@PathVariable String publicId) {
        return ResponseEntity.ok(clinicalService.listNursingNotes(publicId));
    }

    @PostMapping("/ipd/admissions/{publicId}/discharge")
    @PreAuthorize("hasAuthority('IPD_DISCHARGE')")
    public ResponseEntity<AdmissionDto> discharge(@PathVariable String publicId, @Valid @RequestBody DischargeRequest request) {
        return ResponseEntity.ok(clinicalService.dischargePatient(publicId, request));
    }
}
