package com.hms.tenant.repository;

import com.hms.tenant.domain.Branch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BranchRepository extends JpaRepository<Branch, Long> {
    List<Branch> findByOrgIdAndDeletedAtIsNull(Long orgId);
    Optional<Branch> findByOrgIdAndPublicIdAndDeletedAtIsNull(Long orgId, String publicId);
    Optional<Branch> findByOrgIdAndIdAndDeletedAtIsNull(Long orgId, Long id);
}
