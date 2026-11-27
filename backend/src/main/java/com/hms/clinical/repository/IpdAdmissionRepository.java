package com.hms.clinical.repository;

import com.hms.clinical.domain.IpdAdmission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IpdAdmissionRepository extends JpaRepository<IpdAdmission, Long> {
    Optional<IpdAdmission> findByOrgIdAndPublicId(Long orgId, String publicId);
    List<IpdAdmission> findByOrgIdAndBranchIdOrderByAdmittedAtDesc(Long orgId, Long branchId);
    long countByOrgIdAndBranchIdAndStatus(Long orgId, Long branchId, IpdAdmission.Status status);
}
