package com.hms.shared.audit;

import com.hms.shared.context.CurrentUser;
import com.hms.shared.context.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PhiAuditService {

    private final PhiAuditLogRepository repository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logEvent(
            Long orgId,
            Long branchId,
            Long actorUserId,
            String actorRole,
            Long patientId,
            PhiAction action,
            String resourceType,
            String resourceId,
            Map<String, Object> details
    ) {
        HttpServletRequest req = currentRequest();
        String ip = req != null ? extractClientIp(req) : null;
        String ua = req != null ? truncate(req.getHeader("User-Agent"), 255) : null;

        PhiAuditLog entry = PhiAuditLog.builder()
                .orgId(orgId)
                .branchId(branchId)
                .actorUserId(actorUserId)
                .actorRole(actorRole)
                .patientId(patientId)
                .action(action)
                .resourceType(resourceType)
                .resourceId(resourceId)
                .ipAddress(ip)
                .userAgent(ua)
                .correlationId(TenantContext.getCorrelationId())
                .details(details)
                .occurredAt(Instant.now())
                .build();

        repository.save(entry);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logForCurrentActor(PhiAction action, String resourceType, String resourceId, Long patientId, Map<String, Object> details) {
        CurrentUser user = TenantContext.getCurrentUser().orElse(null);
        Long orgId = TenantContext.getOrgId().orElse(0L);
        Long branchId = user != null ? user.activeBranchId() : null;
        Long userId = user != null ? user.userId() : null;
        String role = user != null && !user.roles().isEmpty() ? String.join(",", user.roles()) : null;
        logEvent(orgId, branchId, userId, role, patientId, action, resourceType, resourceId, details);
    }

    private HttpServletRequest currentRequest() {
        var attrs = RequestContextHolder.getRequestAttributes();
        return attrs instanceof ServletRequestAttributes sra ? sra.getRequest() : null;
    }

    private String extractClientIp(HttpServletRequest req) {
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return truncate(forwarded.split(",")[0].trim(), 45);
        }
        return truncate(req.getRemoteAddr(), 45);
    }

    private String truncate(String val, int max) {
        if (val == null) {
            return null;
        }
        return val.length() <= max ? val : val.substring(0, max);
    }
}
