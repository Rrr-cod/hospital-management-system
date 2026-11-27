package com.hms.clinical.repository;

import com.hms.clinical.domain.Ward;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WardRepository extends JpaRepository<Ward, Long> {
    List<Ward> findByOrgIdAndBranchIdAndActiveTrueOrderByNameAsc(Long orgId, Long branchId);
    Optional<Ward> findByOrgIdAndPublicId(Long orgId, String publicId);
}
