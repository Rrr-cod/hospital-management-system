package com.hms.patient.repository;

import com.hms.patient.domain.AbdmLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AbdmLinkRepository extends JpaRepository<AbdmLink, Long> {
    Optional<AbdmLink> findByOrgIdAndPatientId(Long orgId, Long patientId);
}
