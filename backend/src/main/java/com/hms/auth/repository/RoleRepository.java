package com.hms.auth.repository;

import com.hms.auth.domain.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    @Query("SELECT r FROM Role r LEFT JOIN FETCH r.permissions WHERE (r.orgId IS NULL OR r.orgId = :orgId) AND r.code = :code")
    Optional<Role> findByCodeWithPermissions(@Param("orgId") Long orgId, @Param("code") String code);

    @Query("SELECT r FROM Role r WHERE r.orgId IS NULL OR r.orgId = :orgId ORDER BY r.code ASC")
    List<Role> findAvailableRoles(@Param("orgId") Long orgId);
}
