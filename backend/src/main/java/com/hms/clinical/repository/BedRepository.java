package com.hms.clinical.repository;

import com.hms.clinical.domain.Bed;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BedRepository extends JpaRepository<Bed, Long> {
    List<Bed> findByOrgIdAndBranchIdOrderByWardIdAscBedNumberAsc(Long orgId, Long branchId);
    Optional<Bed> findByOrgIdAndPublicId(Long orgId, String publicId);
    long countByOrgIdAndBranchIdAndStatus(Long orgId, Long branchId, Bed.Status status);
    long countByOrgIdAndBranchId(Long orgId, Long branchId);
}
