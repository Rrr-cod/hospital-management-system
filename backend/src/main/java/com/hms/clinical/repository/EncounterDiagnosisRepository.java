package com.hms.clinical.repository;

import com.hms.clinical.domain.EncounterDiagnosis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EncounterDiagnosisRepository extends JpaRepository<EncounterDiagnosis, Long> {
    List<EncounterDiagnosis> findByOrgIdAndEncounterId(Long orgId, Long encounterId);
    void deleteByOrgIdAndEncounterId(Long orgId, Long encounterId);
}
