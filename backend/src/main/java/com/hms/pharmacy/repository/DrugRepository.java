package com.hms.pharmacy.repository;

import com.hms.pharmacy.domain.Drug;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DrugRepository extends JpaRepository<Drug, Long> {
    Optional<Drug> findByOrgIdAndPublicIdAndDeletedAtIsNull(Long orgId, String publicId);

    @Query("""
            SELECT d FROM Drug d WHERE d.orgId = :orgId AND d.deletedAt IS NULL AND d.active = true
              AND (:q IS NULL OR :q = '' OR LOWER(d.brandName) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(d.genericComposition) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(d.sku) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY d.brandName ASC
            """)
    List<Drug> searchDrugs(@Param("orgId") Long orgId, @Param("q") String q);
}
