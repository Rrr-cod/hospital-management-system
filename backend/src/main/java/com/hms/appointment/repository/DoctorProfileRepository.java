package com.hms.appointment.repository;

import com.hms.appointment.domain.DoctorProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DoctorProfileRepository extends JpaRepository<DoctorProfile, Long> {
    List<DoctorProfile> findByOrgIdOrderByIdAsc(Long orgId);
    Optional<DoctorProfile> findByOrgIdAndPublicId(Long orgId, String publicId);
    Optional<DoctorProfile> findByOrgIdAndUserId(Long orgId, Long userId);
}
