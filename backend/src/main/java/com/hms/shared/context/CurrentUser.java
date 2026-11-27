package com.hms.shared.context;

import java.util.Set;
import java.util.UUID;

public record CurrentUser(
        Long userId,
        UUID publicId,
        Long orgId,
        Long activeBranchId,
        Set<Long> permittedBranchIds,
        Set<String> roles,
        Set<String> permissions,
        String locale
) {
    public boolean hasBranchAccess(Long branchId) {
        return branchId != null && permittedBranchIds != null && permittedBranchIds.contains(branchId);
    }
}
