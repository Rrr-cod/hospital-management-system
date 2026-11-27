package com.hms.tenant.repository;

import com.hms.tenant.domain.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {
    Optional<Organization> findByCodeIgnoreCaseAndDeletedAtIsNull(String code);
    Optional<Organization> findByPublicIdAndDeletedAtIsNull(String publicId);
}
