package com.hms.appointment.repository;

import com.hms.appointment.domain.DoctorSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DoctorScheduleRepository extends JpaRepository<DoctorSchedule, Long> {
    List<DoctorSchedule> findByOrgIdAndBranchIdAndDoctorIdAndDayOfWeekAndActiveTrue(
            Long orgId, Long branchId, Long doctorId, int dayOfWeek);
    List<DoctorSchedule> findByOrgIdAndBranchIdAndDoctorIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(
            Long orgId, Long branchId, Long doctorId);
}
