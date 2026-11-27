package com.hms.billing.repository;

import com.hms.billing.domain.PayerTariff;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PayerTariffRepository extends JpaRepository<PayerTariff, Long> {
    List<PayerTariff> findByOrgIdAndActiveTrueOrderByNameAsc(Long orgId);
    Optional<PayerTariff> findByOrgIdAndPublicId(Long orgId, String publicId);
}
