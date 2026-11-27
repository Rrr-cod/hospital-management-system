package com.hms.config;

import com.hms.shared.context.TenantContext;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.hibernate.Session;
import org.springframework.stereotype.Component;

@Aspect
@Component
@RequiredArgsConstructor
public class JpaTenancyAspect {

    private final EntityManager entityManager;

    @Before("within(@org.springframework.stereotype.Service *) && @within(org.springframework.transaction.annotation.Transactional) || " +
            "execution(@org.springframework.transaction.annotation.Transactional * com.hms..*(..))")
    public void enableTenantFilter() {
        TenantContext.getOrgId().ifPresent(orgId -> {
            Session session = entityManager.unwrap(Session.class);
            if (session.getEnabledFilter("tenantFilter") == null) {
                session.enableFilter("tenantFilter").setParameter("orgId", orgId);
            }
        });
    }
}
