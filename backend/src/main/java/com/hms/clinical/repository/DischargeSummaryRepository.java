package com.hms.clinical.repository;

import com.hms.clinical.domain.DischargeSummary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DischargeSummaryRepository extends JpaRepository<DischargeSummary, Long> {
    Optional<DischargeSummary> findByOrgIdAndAdmissionId(Long orgId, Long admissionId);
}
