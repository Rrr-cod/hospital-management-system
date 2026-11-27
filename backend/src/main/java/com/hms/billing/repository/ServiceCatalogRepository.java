package com.hms.billing.repository;

import com.hms.billing.domain.ServiceCatalog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ServiceCatalogRepository extends JpaRepository<ServiceCatalog, Long> {
    List<ServiceCatalog> findByOrgIdAndActiveTrueOrderByNameAsc(Long orgId);
    Optional<ServiceCatalog> findByOrgIdAndPublicId(Long orgId, String publicId);
}
