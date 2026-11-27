package com.hms.appointment.repository;

import com.hms.appointment.domain.OpdToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface OpdTokenRepository extends JpaRepository<OpdToken, Long> {
    Optional<OpdToken> findByOrgIdAndAppointmentId(Long orgId, Long appointmentId);

    List<OpdToken> findByOrgIdAndBranchIdAndTokenDateOrderByTokenNumberAsc(Long orgId, Long branchId, LocalDate date);

    @Query("SELECT COALESCE(MAX(t.tokenNumber), 0) FROM OpdToken t WHERE t.orgId = :orgId AND t.branchId = :branchId AND t.doctorId = :doctorId AND t.tokenDate = :tokenDate")
    int findMaxTokenNumber(@Param("orgId") Long orgId, @Param("branchId") Long branchId, @Param("doctorId") Long doctorId, @Param("tokenDate") LocalDate tokenDate);
}
