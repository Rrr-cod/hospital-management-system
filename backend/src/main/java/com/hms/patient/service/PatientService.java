package com.hms.patient.service;

import com.hms.patient.domain.AbdmLink;
import com.hms.patient.domain.Patient;
import com.hms.patient.domain.PatientConsent;
import com.hms.patient.domain.PatientDocument;
import com.hms.patient.dto.PatientDtos.*;
import com.hms.patient.repository.AbdmLinkRepository;
import com.hms.patient.repository.PatientConsentRepository;
import com.hms.patient.repository.PatientDocumentRepository;
import com.hms.patient.repository.PatientRepository;
import com.hms.shared.audit.AuditPhi;
import com.hms.shared.audit.PhiAction;
import com.hms.shared.audit.PhiAuditService;
import com.hms.shared.context.TenantContext;
import com.hms.shared.crypto.BlindIndexService;
import com.hms.shared.crypto.FieldEncryptionService;
import com.hms.shared.dto.PageResponse;
import com.hms.shared.exception.BusinessRuleException;
import com.hms.shared.exception.ResourceNotFoundException;
import com.hms.shared.outbox.OutboxPublisher;
import com.hms.shared.storage.ObjectStorageService;
import com.hms.shared.util.FinancialYearUtil;
import com.hms.shared.util.PiiMasker;
import com.hms.tenant.domain.Branch;
import com.hms.tenant.repository.BranchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PatientService {

    private static final String PHONE_AAD = "patients.phone";
    private static final String EMAIL_AAD = "patients.email";
    private static final String ADDR_AAD = "patients.address";
    private static final String EMG_PHONE_AAD = "patients.emergency_phone";
    private static final String ABHA_AAD = "abdm_links.abha_number";

    private final PatientRepository patientRepository;
    private final PatientConsentRepository consentRepository;
    private final AbdmLinkRepository abdmLinkRepository;
    private final PatientDocumentRepository documentRepository;
    private final BranchRepository branchRepository;
    private final JdbcTemplate jdbcTemplate;
    private final FieldEncryptionService encryptionService;
    private final BlindIndexService blindIndexService;
    private final ObjectStorageService objectStorageService;
    private final PhiAuditService auditService;
    private final OutboxPublisher outboxPublisher;

    @Transactional
    public PatientSummaryResponse register(RegisterPatientRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        Long actorId = TenantContext.requireUserId();

        Branch branch = branchRepository.findByOrgIdAndIdAndDeletedAtIsNull(orgId, branchId)
                .orElseThrow(() -> new ResourceNotFoundException("BRANCH_NOT_FOUND", "Active branch not found"));

        String uhid = generateNextUhid(branch);

        Patient p = new Patient();
        p.setOrgId(orgId);
        p.setRegisteredBranchId(branchId);
        p.setUhid(uhid);
        p.setFirstName(req.firstName().trim());
        p.setMiddleName(trimOrNull(req.middleName()));
        p.setLastName(trimOrNull(req.lastName()));
        p.setDateOfBirth(req.dateOfBirth());
        p.setAgeYearsApprox(req.ageYearsApprox());
        p.setGender(req.gender());
        p.setBloodGroup(req.bloodGroup() != null ? req.bloodGroup() : Patient.BloodGroup.UNKNOWN);
        p.setPhoneEnc(encryptionService.encrypt(req.phone().trim(), orgId, PHONE_AAD));
        p.setPhoneHash(blindIndexService.hashPhone(orgId, req.phone()));

        if (req.email() != null && !req.email().isBlank()) {
            p.setEmailEnc(encryptionService.encrypt(req.email().trim().toLowerCase(), orgId, EMAIL_AAD));
            p.setEmailHash(blindIndexService.hashEmail(orgId, req.email()));
        }
        if (req.address() != null && !req.address().isBlank()) {
            p.setAddressEnc(encryptionService.encrypt(req.address().trim(), orgId, ADDR_AAD));
        }
        p.setCity(trimOrNull(req.city()));
        p.setState(trimOrNull(req.state()));
        p.setPincode(trimOrNull(req.pincode()));
        p.setEmergencyContactName(trimOrNull(req.emergencyContactName()));
        if (req.emergencyContactPhone() != null && !req.emergencyContactPhone().isBlank()) {
            p.setEmergencyContactPhoneEnc(encryptionService.encrypt(req.emergencyContactPhone().trim(), orgId, EMG_PHONE_AAD));
        }
        p.setEmergencyContactRelation(trimOrNull(req.emergencyContactRelation()));
        p.setAllergiesSummary(trimOrNull(req.allergiesSummary()));
        p.setChronicConditionsSummary(trimOrNull(req.chronicConditionsSummary()));
        p.setPreferredLocale(req.preferredLocale() != null ? req.preferredLocale() : "en");
        p.setCreatedBy(actorId);
        p = patientRepository.save(p);

        AbdmLink abdmLink = null;
        if (req.abhaAddress() != null && !req.abhaAddress().isBlank()) {
            abdmLink = new AbdmLink();
            abdmLink.setOrgId(orgId);
            abdmLink.setPatientId(p.getId());
            abdmLink.setAbhaAddress(req.abhaAddress().trim().toLowerCase());
            abdmLink.setVerificationStatus(AbdmLink.VerificationStatus.UNVERIFIED);
            abdmLink = abdmLinkRepository.save(abdmLink);
        }

        if (req.consents() != null) {
            for (ConsentItemRequest c : req.consents()) {
                saveConsent(orgId, p.getId(), actorId, p.getPreferredLocale(), c);
            }
        }

        auditService.logForCurrentActor(PhiAction.CREATE, "PATIENT", p.getPublicId(), p.getId(), Map.of("uhid", p.getUhid()));
        outboxPublisher.publish("PATIENT", p.getPublicId(), "PATIENT_REGISTERED", Map.of("uhid", p.getUhid()));

        return toSummary(orgId, p, abdmLink);
    }

    @Transactional(readOnly = true)
    public PageResponse<PatientSummaryResponse> search(String query, int page, int size) {
        Long orgId = TenantContext.requireOrgId();
        String trimmed = query != null ? query.trim() : "";
        String phoneHash = trimmed.matches(".*\\d{10}.*") ? blindIndexService.hashPhone(orgId, trimmed) : null;

        var result = patientRepository.searchPatients(orgId, trimmed, phoneHash, PageRequest.of(page, Math.min(size, 100)))
                .map(p -> toSummary(orgId, p, abdmLinkRepository.findByOrgIdAndPatientId(orgId, p.getId()).orElse(null)));
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    @AuditPhi(action = PhiAction.PHI_VIEW, resourceType = "PATIENT", resourceIdParam = "publicId")
    public PatientDetailResponse getDetail(String publicId) {
        Long orgId = TenantContext.requireOrgId();
        Patient p = requireEntityByPublicId(orgId, publicId);
        AbdmLink abdm = abdmLinkRepository.findByOrgIdAndPatientId(orgId, p.getId()).orElse(null);
        List<ConsentResponse> consents = consentRepository.findByOrgIdAndPatientIdOrderByGrantedAtDesc(orgId, p.getId())
                .stream()
                .map(c -> new ConsentResponse(c.getId(), c.getConsentPurpose(), c.getPolicyVersion(),
                        c.isGranted(), c.getCaptureChannel(), c.getGrantedAt(), c.getRevokedAt()))
                .toList();
        List<DocumentResponse> docs = documentRepository.findByOrgIdAndPatientIdAndDeletedAtIsNullOrderByCreatedAtDesc(orgId, p.getId())
                .stream()
                .map(d -> new DocumentResponse(d.getPublicId(), d.getDocumentType(), d.getTitle(), d.getContentType(), d.getFileSizeBytes(), d.getCreatedAt()))
                .toList();

        return new PatientDetailResponse(
                p.getPublicId(),
                p.getUhid(),
                p.getFirstName(),
                p.getMiddleName(),
                p.getLastName(),
                p.getFullName(),
                p.getDateOfBirth(),
                p.getAgeYearsApprox(),
                computeAgeDisplay(p),
                p.getGender(),
                p.getBloodGroup(),
                encryptionService.decrypt(p.getPhoneEnc(), orgId, PHONE_AAD),
                encryptionService.decrypt(p.getEmailEnc(), orgId, EMAIL_AAD),
                encryptionService.decrypt(p.getAddressEnc(), orgId, ADDR_AAD),
                p.getCity(),
                p.getState(),
                p.getPincode(),
                p.getEmergencyContactName(),
                encryptionService.decrypt(p.getEmergencyContactPhoneEnc(), orgId, EMG_PHONE_AAD),
                p.getEmergencyContactRelation(),
                p.getAllergiesSummary(),
                p.getChronicConditionsSummary(),
                p.getPreferredLocale(),
                abdm != null ? abdm.getAbhaAddress() : null,
                abdm != null ? abdm.getVerificationStatus() : AbdmLink.VerificationStatus.UNVERIFIED,
                consents,
                docs,
                p.getCreatedAt()
        );
    }

    @Transactional
    public ConsentResponse recordConsent(String patientPublicId, ConsentItemRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long actorId = TenantContext.requireUserId();
        Patient p = requireEntityByPublicId(orgId, patientPublicId);
        PatientConsent saved = saveConsent(orgId, p.getId(), actorId, p.getPreferredLocale(), req);
        auditService.logForCurrentActor(PhiAction.CONSENT_CHANGE, "PATIENT_CONSENT", p.getPublicId(), p.getId(),
                Map.of("purpose", req.purpose().name(), "granted", req.granted()));
        return new ConsentResponse(saved.getId(), saved.getConsentPurpose(), saved.getPolicyVersion(),
                saved.isGranted(), saved.getCaptureChannel(), saved.getGrantedAt(), saved.getRevokedAt());
    }

    @Transactional
    public void linkAbdm(String patientPublicId, LinkAbdmRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Patient p = requireEntityByPublicId(orgId, patientPublicId);

        AbdmLink link = abdmLinkRepository.findByOrgIdAndPatientId(orgId, p.getId()).orElseGet(() -> {
            AbdmLink fresh = new AbdmLink();
            fresh.setOrgId(orgId);
            fresh.setPatientId(p.getId());
            return fresh;
        });

        if (req.abhaNumber() != null && !req.abhaNumber().isBlank()) {
            link.setAbhaNumberEnc(encryptionService.encrypt(req.abhaNumber().trim(), orgId, ABHA_AAD));
            link.setAbhaNumberHash(blindIndexService.hashRaw(orgId + ":abha:" + req.abhaNumber().trim()));
        }
        link.setAbhaAddress(req.abhaAddress().trim().toLowerCase());
        link.setVerificationStatus(AbdmLink.VerificationStatus.VERIFIED_DEMO);
        link.setKycVerifiedAt(Instant.now());
        abdmLinkRepository.save(link);

        auditService.logForCurrentActor(PhiAction.UPDATE, "ABDM_LINK", p.getPublicId(), p.getId(),
                Map.of("abhaAddress", link.getAbhaAddress()));
    }

    @Transactional
    public DocumentResponse uploadDocument(String patientPublicId, PatientDocument.DocumentType docType, String title, MultipartFile file) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        Long actorId = TenantContext.requireUserId();
        Patient p = requireEntityByPublicId(orgId, patientPublicId);

        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";
        if (!List.of("application/pdf", "image/jpeg", "image/png").contains(contentType)) {
            throw new BusinessRuleException("INVALID_FILE_TYPE", "error.validation", "Only PDF, JPEG, or PNG files are allowed");
        }

        try {
            byte[] bytes = file.getBytes();
            String sha256 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            String s3Key = String.format("orgs/%d/patients/%s/%s-%s", orgId, p.getPublicId(), UUID.randomUUID(), sanitizeName(file.getOriginalFilename()));

            try {
                objectStorageService.upload(s3Key, bytes, contentType);
            } catch (Exception storageEx) {
                log.warn("Object storage unavailable in dev ({}); storing metadata key {}", storageEx.getMessage(), s3Key);
            }

            PatientDocument doc = new PatientDocument();
            doc.setOrgId(orgId);
            doc.setBranchId(branchId);
            doc.setPatientId(p.getId());
            doc.setDocumentType(docType);
            doc.setTitle(title.trim());
            doc.setS3Key(s3Key);
            doc.setContentType(contentType);
            doc.setFileSizeBytes(bytes.length);
            doc.setChecksumSha256(sha256);
            doc.setUploadedBy(actorId);
            doc = documentRepository.save(doc);

            auditService.logForCurrentActor(PhiAction.CREATE, "PATIENT_DOCUMENT", doc.getPublicId(), p.getId(), Map.of("title", doc.getTitle()));
            return new DocumentResponse(doc.getPublicId(), doc.getDocumentType(), doc.getTitle(), doc.getContentType(), doc.getFileSizeBytes(), doc.getCreatedAt());
        } catch (BusinessRuleException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to process uploaded document", ex);
        }
    }

    @Transactional(readOnly = true)
    @AuditPhi(action = PhiAction.PDF_DOWNLOAD, resourceType = "PATIENT_DOCUMENT", resourceIdParam = "docPublicId")
    public String getDocumentDownloadUrl(String patientPublicId, String docPublicId) {
        Long orgId = TenantContext.requireOrgId();
        Patient p = requireEntityByPublicId(orgId, patientPublicId);
        PatientDocument doc = documentRepository.findByOrgIdAndPublicIdAndDeletedAtIsNull(orgId, docPublicId)
                .filter(d -> d.getPatientId().equals(p.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("DOCUMENT_NOT_FOUND", "Document not found"));
        return objectStorageService.createPresignedDownloadUrl(doc.getS3Key(), Duration.ofSeconds(90));
    }

    // Public lookup helpers for sibling modules (appointment, clinical, pharmacy, lab, billing)
    @Transactional(readOnly = true)
    public Patient requireEntityByPublicId(Long orgId, String publicId) {
        return patientRepository.findByOrgIdAndPublicIdAndDeletedAtIsNull(orgId, publicId)
                .orElseThrow(() -> new ResourceNotFoundException("PATIENT_NOT_FOUND", "Patient not found"));
    }

    @Transactional(readOnly = true)
    public Patient requireEntityById(Long orgId, Long id) {
        return patientRepository.findByOrgIdAndIdAndDeletedAtIsNull(orgId, id)
                .orElseThrow(() -> new ResourceNotFoundException("PATIENT_NOT_FOUND", "Patient not found"));
    }

    public String computeAgeDisplay(Patient p) {
        if (p.getDateOfBirth() != null) {
            int years = Period.between(p.getDateOfBirth(), LocalDate.now(FinancialYearUtil.INDIA_ZONE)).getYears();
            return years + "Y";
        }
        return p.getAgeYearsApprox() != null ? p.getAgeYearsApprox() + "Y" : "N/A";
    }

    private PatientConsent saveConsent(Long orgId, Long patientId, Long actorId, String lang, ConsentItemRequest c) {
        consentRepository.findByOrgIdAndPatientIdAndConsentPurposeAndRevokedAtIsNull(orgId, patientId, c.purpose())
                .ifPresent(prev -> {
                    prev.setRevokedAt(Instant.now());
                    consentRepository.save(prev);
                });

        PatientConsent entity = new PatientConsent();
        entity.setOrgId(orgId);
        entity.setPatientId(patientId);
        entity.setConsentPurpose(c.purpose());
        entity.setPolicyVersion(c.policyVersion());
        entity.setConsentLanguage(lang);
        entity.setGranted(c.granted());
        entity.setCaptureChannel(c.captureChannel());
        entity.setCapturedBy(actorId);
        if (!c.granted()) {
            entity.setRevokedAt(Instant.now());
        }
        return consentRepository.save(entity);
    }

    private String generateNextUhid(Branch branch) {
        int year = LocalDate.now(FinancialYearUtil.INDIA_ZONE).getYear();
        jdbcTemplate.update(
                "INSERT INTO uhid_sequences (branch_id, seq_year, last_val) VALUES (?, ?, 0) ON DUPLICATE KEY UPDATE branch_id = branch_id",
                branch.getId(), year
        );
        Long current = jdbcTemplate.queryForObject(
                "SELECT last_val FROM uhid_sequences WHERE branch_id = ? AND seq_year = ? FOR UPDATE",
                Long.class,
                branch.getId(), year
        );
        long next = (current != null ? current : 0L) + 1L;
        jdbcTemplate.update(
                "UPDATE uhid_sequences SET last_val = ? WHERE branch_id = ? AND seq_year = ?",
                next, branch.getId(), year
        );
        return String.format("%s-%d-%06d", branch.getUhidPrefix(), year, next);
    }

    private PatientSummaryResponse toSummary(Long orgId, Patient p, AbdmLink abdm) {
        String phone = encryptionService.decrypt(p.getPhoneEnc(), orgId, PHONE_AAD);
        return new PatientSummaryResponse(
                p.getPublicId(),
                p.getUhid(),
                p.getFullName(),
                computeAgeDisplay(p),
                p.getGender(),
                p.getBloodGroup(),
                PiiMasker.maskPhone(phone),
                p.getCity(),
                abdm != null ? abdm.getAbhaAddress() : null,
                abdm != null ? abdm.getVerificationStatus() : AbdmLink.VerificationStatus.UNVERIFIED,
                p.getCreatedAt()
        );
    }

    private String trimOrNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }

    private String sanitizeName(String name) {
        if (name == null) return "file";
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
