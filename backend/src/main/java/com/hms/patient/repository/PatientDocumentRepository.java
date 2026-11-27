package com.hms.patient.repository;

import com.hms.patient.domain.PatientDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PatientDocumentRepository extends JpaRepository<PatientDocument, Long> {
    List<PatientDocument> findByOrgIdAndPatientIdAndDeletedAtIsNullOrderByCreatedAtDesc(Long orgId, Long patientId);
    Optional<PatientDocument> findByOrgIdAndPublicIdAndDeletedAtIsNull(Long orgId, String publicId);
}
