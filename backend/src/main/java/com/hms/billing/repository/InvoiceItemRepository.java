package com.hms.billing.repository;

import com.hms.billing.domain.InvoiceItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InvoiceItemRepository extends JpaRepository<InvoiceItem, Long> {
    List<InvoiceItem> findByOrgIdAndInvoiceId(Long orgId, Long invoiceId);
}
