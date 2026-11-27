package com.hms.patient.repository;

import com.hms.patient.domain.PatientConsent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PatientConsentRepository extends JpaRepository<PatientConsent, Long> {
    List<PatientConsent> findByOrgIdAndPatientIdOrderByGrantedAtDesc(Long orgId, Long patientId);
    Optional<PatientConsent> findByOrgIdAndPatientIdAndConsentPurposeAndRevokedAtIsNull(
            Long orgId, Long patientId, PatientConsent.Purpose purpose);
}
