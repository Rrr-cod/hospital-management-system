package com.hms.patient.api;

import com.hms.patient.domain.PatientDocument;
import com.hms.patient.dto.PatientDtos.*;
import com.hms.patient.service.PatientService;
import com.hms.shared.dto.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/patients")
@RequiredArgsConstructor
public class PatientController {

    private final PatientService patientService;

    @PostMapping
    @PreAuthorize("hasAuthority('PATIENT_WRITE')")
    public ResponseEntity<PatientSummaryResponse> register(@Valid @RequestBody RegisterPatientRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(patientService.register(request));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PATIENT_READ')")
    public ResponseEntity<PageResponse<PatientSummaryResponse>> search(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(patientService.search(q, page, size));
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasAuthority('PATIENT_READ')")
    public ResponseEntity<PatientDetailResponse> getDetail(@PathVariable String publicId) {
        return ResponseEntity.ok(patientService.getDetail(publicId));
    }

    @PostMapping("/{publicId}/consents")
    @PreAuthorize("hasAuthority('PATIENT_WRITE')")
    public ResponseEntity<ConsentResponse> recordConsent(
            @PathVariable String publicId,
            @Valid @RequestBody ConsentItemRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(patientService.recordConsent(publicId, request));
    }

    @PostMapping("/{publicId}/abdm/link")
    @PreAuthorize("hasAuthority('PATIENT_WRITE')")
    public ResponseEntity<Void> linkAbdm(@PathVariable String publicId, @Valid @RequestBody LinkAbdmRequest request) {
        patientService.linkAbdm(publicId, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/{publicId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('PATIENT_WRITE')")
    public ResponseEntity<DocumentResponse> uploadDocument(
            @PathVariable String publicId,
            @RequestParam PatientDocument.DocumentType documentType,
            @RequestParam String title,
            @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(patientService.uploadDocument(publicId, documentType, title, file));
    }

    @GetMapping("/{publicId}/documents/{docPublicId}/download")
    @PreAuthorize("hasAuthority('PATIENT_READ')")
    public ResponseEntity<Map<String, String>> getDownloadUrl(
            @PathVariable String publicId,
            @PathVariable String docPublicId
    ) {
        return ResponseEntity.ok(Map.of("url", patientService.getDocumentDownloadUrl(publicId, docPublicId)));
    }
}
