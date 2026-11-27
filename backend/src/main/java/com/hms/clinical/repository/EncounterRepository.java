package com.hms.clinical.repository;

import com.hms.clinical.domain.Encounter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EncounterRepository extends JpaRepository<Encounter, Long> {
    Optional<Encounter> findByOrgIdAndPublicId(Long orgId, String publicId);
    Optional<Encounter> findByOrgIdAndAppointmentId(Long orgId, Long appointmentId);
    List<Encounter> findByOrgIdAndPatientIdOrderByStartedAtDesc(Long orgId, Long patientId);
    List<Encounter> findByOrgIdAndBranchIdOrderByStartedAtDesc(Long orgId, Long branchId);
}
