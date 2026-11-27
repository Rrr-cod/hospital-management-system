package com.hms.billing.repository;

import com.hms.billing.domain.CreditNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CreditNoteRepository extends JpaRepository<CreditNote, Long> {
    List<CreditNote> findByOrgIdAndOriginalInvoiceId(Long orgId, Long invoiceId);
}
