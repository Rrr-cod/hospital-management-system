package com.hms.tenant.repository;

import com.hms.tenant.domain.Department;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
    List<Department> findByOrgIdAndBranchIdAndDeletedAtIsNullOrderByNameAsc(Long orgId, Long branchId);
    Optional<Department> findByOrgIdAndPublicIdAndDeletedAtIsNull(Long orgId, String publicId);
}
