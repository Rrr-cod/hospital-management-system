package com.hms.clinical.repository;

import com.hms.clinical.domain.Icd10Code;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface Icd10CodeRepository extends JpaRepository<Icd10Code, String> {
    @Query("SELECT i FROM Icd10Code i WHERE i.active = true AND (LOWER(i.code) LIKE LOWER(CONCAT('%', :q, '%')) OR LOWER(i.shortDescription) LIKE LOWER(CONCAT('%', :q, '%'))) ORDER BY i.code ASC")
    List<Icd10Code> search(@Param("q") String q, Pageable pageable);
}
