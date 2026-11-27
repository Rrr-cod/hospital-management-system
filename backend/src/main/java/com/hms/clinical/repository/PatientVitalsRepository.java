package com.hms.clinical.repository;

import com.hms.clinical.domain.PatientVitals;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PatientVitalsRepository extends JpaRepository<PatientVitals, Long> {
    List<PatientVitals> findByOrgIdAndEncounterIdOrderByRecordedAtDesc(Long orgId, Long encounterId);
    List<PatientVitals> findByOrgIdAndPatientIdOrderByRecordedAtDesc(Long orgId, Long patientId);
}
