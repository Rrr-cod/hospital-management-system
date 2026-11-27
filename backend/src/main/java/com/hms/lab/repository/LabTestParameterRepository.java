package com.hms.lab.repository;

import com.hms.lab.domain.LabTestParameter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LabTestParameterRepository extends JpaRepository<LabTestParameter, Long> {
    List<LabTestParameter> findByOrgIdAndLabTestIdOrderByDisplayOrderAsc(Long orgId, Long labTestId);
}
