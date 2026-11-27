package com.hms.lab.repository;

import com.hms.lab.domain.LabResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LabResultRepository extends JpaRepository<LabResult, Long> {
    List<LabResult> findByOrgIdAndLabOrderItemId(Long orgId, Long labOrderItemId);
    Optional<LabResult> findByOrgIdAndLabOrderItemIdAndParameterId(Long orgId, Long labOrderItemId, Long parameterId);
}
