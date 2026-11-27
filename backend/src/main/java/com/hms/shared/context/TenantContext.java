package com.hms.shared.context;

import java.util.Optional;

public final class TenantContext {

    private static final ThreadLocal<CurrentUser> CURRENT_USER = new ThreadLocal<>();
    private static final ThreadLocal<Long> EXPLICIT_ORG_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> CORRELATION_ID = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void setCurrentUser(CurrentUser user) {
        CURRENT_USER.set(user);
        if (user != null) {
            EXPLICIT_ORG_ID.set(user.orgId());
        }
    }

    public static void setOrgId(Long orgId) {
        EXPLICIT_ORG_ID.set(orgId);
    }

    public static Optional<CurrentUser> getCurrentUser() {
        return Optional.ofNullable(CURRENT_USER.get());
    }

    public static Long requireUserId() {
        return getCurrentUser()
                .map(CurrentUser::userId)
                .orElseThrow(() -> new IllegalStateException("No authenticated user in TenantContext"));
    }

    public static Optional<Long> getOrgId() {
        CurrentUser user = CURRENT_USER.get();
        if (user != null && user.orgId() != null) {
            return Optional.of(user.orgId());
        }
        return Optional.ofNullable(EXPLICIT_ORG_ID.get());
    }

    public static Long requireOrgId() {
        return getOrgId()
                .orElseThrow(() -> new IllegalStateException("No tenant orgId in TenantContext"));
    }

    public static Long requireBranchId() {
        return getCurrentUser()
                .map(CurrentUser::activeBranchId)
                .orElseThrow(() -> new IllegalStateException("No active branchId in TenantContext"));
    }

    public static void setCorrelationId(String correlationId) {
        CORRELATION_ID.set(correlationId);
    }

    public static String getCorrelationId() {
        return CORRELATION_ID.get();
    }

    public static void clear() {
        CURRENT_USER.remove();
        EXPLICIT_ORG_ID.remove();
        CORRELATION_ID.remove();
    }
}
