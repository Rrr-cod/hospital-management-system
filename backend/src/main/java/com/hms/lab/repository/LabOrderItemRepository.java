package com.hms.lab.repository;

import com.hms.lab.domain.LabOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LabOrderItemRepository extends JpaRepository<LabOrderItem, Long> {
    List<LabOrderItem> findByOrgIdAndLabOrderId(Long orgId, Long labOrderId);
    Optional<LabOrderItem> findByOrgIdAndPublicId(Long orgId, String publicId);
}
