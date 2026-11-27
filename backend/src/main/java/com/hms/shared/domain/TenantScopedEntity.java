package com.hms.shared.domain;

import com.hms.shared.context.TenantContext;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

@Getter
@Setter
@MappedSuperclass
@FilterDef(name = "tenantFilter", parameters = @ParamDef(name = "orgId", type = Long.class))
@Filter(name = "tenantFilter", condition = "org_id = :orgId")
public abstract class TenantScopedEntity extends BaseEntity {

    @Column(name = "org_id", nullable = false, updatable = false)
    private Long orgId;

    @PrePersist
    protected void populateTenant() {
        if (this.orgId == null) {
            this.orgId = TenantContext.requireOrgId();
        }
    }
}
