package com.hms.auth.repository;

import com.hms.auth.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByOrgIdAndUsernameIgnoreCaseAndDeletedAtIsNull(Long orgId, String username);
    Optional<User> findByOrgIdAndPublicIdAndDeletedAtIsNull(Long orgId, String publicId);
    boolean existsByOrgIdAndUsernameIgnoreCaseAndDeletedAtIsNull(Long orgId, String username);
    boolean existsByOrgIdAndEmailHashAndDeletedAtIsNull(Long orgId, String emailHash);
    Page<User> findByOrgIdAndDeletedAtIsNull(Long orgId, Pageable pageable);
}
