package com.hms.portal.repository;

import com.hms.portal.domain.OtpVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {
    Optional<OtpVerification> findFirstByOrgIdAndTargetHashAndPurposeAndVerifiedAtIsNullOrderByCreatedAtDesc(
            Long orgId, String targetHash, OtpVerification.Purpose purpose);
}
