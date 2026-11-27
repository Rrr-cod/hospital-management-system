package com.hms.patient.repository;

import com.hms.patient.domain.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    Optional<Patient> findByOrgIdAndPublicIdAndDeletedAtIsNull(Long orgId, String publicId);

    Optional<Patient> findByOrgIdAndIdAndDeletedAtIsNull(Long orgId, Long id);

    @Query("""
            SELECT p FROM Patient p
            WHERE p.orgId = :orgId AND p.deletedAt IS NULL
              AND (
                :query IS NULL OR :query = ''
                OR LOWER(p.uhid) LIKE LOWER(CONCAT('%', :query, '%'))
                OR LOWER(p.firstName) LIKE LOWER(CONCAT('%', :query, '%'))
                OR LOWER(COALESCE(p.lastName, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                OR (:phoneHash IS NOT NULL AND p.phoneHash = :phoneHash)
              )
            ORDER BY p.createdAt DESC
            """)
    Page<Patient> searchPatients(
            @Param("orgId") Long orgId,
            @Param("query") String query,
            @Param("phoneHash") String phoneHash,
            Pageable pageable
    );
}
