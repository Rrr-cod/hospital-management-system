package com.hms.shared.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PhiAuditLogRepository extends JpaRepository<PhiAuditLog, Long> {
    Page<PhiAuditLog> findByOrgIdOrderByOccurredAtDesc(Long orgId, Pageable pageable);
    Page<PhiAuditLog> findByOrgIdAndPatientIdOrderByOccurredAtDesc(Long orgId, Long patientId, Pageable pageable);
}
