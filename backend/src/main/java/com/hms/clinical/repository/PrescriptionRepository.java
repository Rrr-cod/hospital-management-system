package com.hms.clinical.repository;

import com.hms.clinical.domain.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    Optional<Prescription> findByOrgIdAndPublicId(Long orgId, String publicId);
    Optional<Prescription> findByOrgIdAndEncounterId(Long orgId, Long encounterId);
    List<Prescription> findByOrgIdAndPatientIdOrderByCreatedAtDesc(Long orgId, Long patientId);
}
