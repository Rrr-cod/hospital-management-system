package com.hms.appointment.repository;

import com.hms.appointment.domain.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    Optional<Appointment> findByOrgIdAndPublicId(Long orgId, String publicId);

    List<Appointment> findByOrgIdAndBranchIdAndDoctorIdAndAppointmentDateAndStatusNotIn(
            Long orgId, Long branchId, Long doctorId, LocalDate date, Collection<Appointment.Status> excludedStatuses);

    List<Appointment> findByOrgIdAndBranchIdAndAppointmentDateOrderBySlotStartTimeAsc(
            Long orgId, Long branchId, LocalDate date);

    long countByOrgIdAndBranchIdAndAppointmentDateAndStatusNotIn(
            Long orgId, Long branchId, LocalDate date, Collection<Appointment.Status> excludedStatuses);
}
