package com.hms.lab.repository;

import com.hms.lab.domain.LabSample;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LabSampleRepository extends JpaRepository<LabSample, Long> {
    Optional<LabSample> findByOrgIdAndLabOrderItemId(Long orgId, Long labOrderItemId);
    Optional<LabSample> findByOrgIdAndBarcode(Long orgId, String barcode);
}
