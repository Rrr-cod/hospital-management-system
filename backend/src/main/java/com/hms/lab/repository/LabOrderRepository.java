package com.hms.lab.repository;

import com.hms.lab.domain.LabOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LabOrderRepository extends JpaRepository<LabOrder, Long> {
    Optional<LabOrder> findByOrgIdAndPublicId(Long orgId, String publicId);
    List<LabOrder> findByOrgIdAndBranchIdOrderByOrderedAtDesc(Long orgId, Long branchId);
    long countByOrgIdAndBranchIdAndStatusIn(Long orgId, Long branchId, java.util.Collection<LabOrder.Status> statuses);
}
