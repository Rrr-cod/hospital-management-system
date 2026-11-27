package com.hms.clinical.repository;

import com.hms.clinical.domain.ClinicalAddendum;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClinicalAddendumRepository extends JpaRepository<ClinicalAddendum, Long> {
    List<ClinicalAddendum> findByOrgIdAndEncounterIdOrderByCreatedAtAsc(Long orgId, Long encounterId);
}
