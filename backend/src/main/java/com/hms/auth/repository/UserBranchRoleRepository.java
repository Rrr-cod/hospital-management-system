package com.hms.auth.repository;

import com.hms.auth.domain.UserBranchRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserBranchRoleRepository extends JpaRepository<UserBranchRole, Long> {

    @Query("""
            SELECT ubr FROM UserBranchRole ubr
            JOIN FETCH ubr.branch b
            JOIN FETCH ubr.role r
            LEFT JOIN FETCH r.permissions
            WHERE ubr.orgId = :orgId AND ubr.user.id = :userId AND b.deletedAt IS NULL
            """)
    List<UserBranchRole> findActiveAssignmentsWithPermissions(@Param("orgId") Long orgId, @Param("userId") Long userId);

    void deleteByOrgIdAndUserId(Long orgId, Long userId);
}
