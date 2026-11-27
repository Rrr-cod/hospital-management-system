package com.hms.pharmacy.repository;

import com.hms.pharmacy.domain.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    List<Supplier> findByOrgIdAndActiveTrueOrderByNameAsc(Long orgId);
    Optional<Supplier> findByOrgIdAndPublicId(Long orgId, String publicId);
}
