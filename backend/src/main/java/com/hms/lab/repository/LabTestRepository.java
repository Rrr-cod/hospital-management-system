package com.hms.lab.repository;

import com.hms.lab.domain.LabTest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LabTestRepository extends JpaRepository<LabTest, Long> {
    List<LabTest> findByOrgIdAndActiveTrueOrderByNameAsc(Long orgId);
    Optional<LabTest> findByOrgIdAndPublicId(Long orgId, String publicId);
}
