package com.hms.clinical.repository;

import com.hms.clinical.domain.PrescriptionItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PrescriptionItemRepository extends JpaRepository<PrescriptionItem, Long> {
    List<PrescriptionItem> findByOrgIdAndPrescriptionId(Long orgId, Long prescriptionId);
    void deleteByOrgIdAndPrescriptionId(Long orgId, Long prescriptionId);
}
