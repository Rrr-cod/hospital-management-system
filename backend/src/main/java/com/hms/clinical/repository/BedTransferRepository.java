package com.hms.clinical.repository;

import com.hms.clinical.domain.BedTransfer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BedTransferRepository extends JpaRepository<BedTransfer, Long> {
    Optional<BedTransfer> findFirstByOrgIdAndAdmissionIdAndEndedAtIsNullOrderByStartedAtDesc(Long orgId, Long admissionId);
}
