package com.hms.shared.audit;

import lombok.RequiredArgsConstructor;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.util.Map;

@Aspect
@Component
@RequiredArgsConstructor
public class PhiAuditAspect {

    private final PhiAuditService auditService;

    @AfterReturning("@annotation(auditPhi)")
    public void recordPhiAccess(JoinPoint joinPoint, AuditPhi auditPhi) {
        String resourceId = resolveResourceId(joinPoint, auditPhi.resourceIdParam());
        auditService.logForCurrentActor(
                auditPhi.action(),
                auditPhi.resourceType(),
                resourceId,
                null,
                Map.of("method", joinPoint.getSignature().getName())
        );
    }

    private String resolveResourceId(JoinPoint joinPoint, String targetParam) {
        if (joinPoint.getSignature() instanceof MethodSignature sig) {
            String[] names = sig.getParameterNames();
            Object[] args = joinPoint.getArgs();
            if (names != null) {
                for (int i = 0; i < names.length; i++) {
                    if (targetParam.equals(names[i]) && args[i] != null) {
                        return args[i].toString();
                    }
                }
            }
        }
        return "UNKNOWN";
    }
}
