package com.hms.billing.repository;

import com.hms.billing.domain.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByOrgIdAndPublicId(Long orgId, String publicId);
    List<Invoice> findTop50ByOrgIdAndBranchIdOrderByCreatedAtDesc(Long orgId, Long branchId);
}
