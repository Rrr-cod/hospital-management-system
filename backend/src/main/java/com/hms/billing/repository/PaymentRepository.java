package com.hms.billing.repository;

import com.hms.billing.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByOrgIdAndInvoiceIdOrderByPaidAtDesc(Long orgId, Long invoiceId);
}
