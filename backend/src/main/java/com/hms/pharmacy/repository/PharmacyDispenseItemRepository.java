package com.hms.pharmacy.repository;

import com.hms.pharmacy.domain.PharmacyDispenseItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PharmacyDispenseItemRepository extends JpaRepository<PharmacyDispenseItem, Long> {
    List<PharmacyDispenseItem> findByOrgIdAndDispenseId(Long orgId, Long dispenseId);
}
