package com.hms.pharmacy.repository;

import com.hms.pharmacy.domain.PharmacyDispense;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PharmacyDispenseRepository extends JpaRepository<PharmacyDispense, Long> {
    List<PharmacyDispense> findTop50ByOrgIdAndBranchIdOrderByDispensedAtDesc(Long orgId, Long branchId);
}
