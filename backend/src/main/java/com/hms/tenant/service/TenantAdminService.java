package com.hms.tenant.service;

import com.hms.shared.audit.PhiAuditLog;
import com.hms.shared.audit.PhiAuditLogRepository;
import com.hms.shared.context.TenantContext;
import com.hms.shared.dto.PageResponse;
import com.hms.shared.exception.ConflictException;
import com.hms.tenant.domain.Branch;
import com.hms.tenant.domain.Department;
import com.hms.tenant.repository.BranchRepository;
import com.hms.tenant.repository.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TenantAdminService {

    private final BranchRepository branchRepository;
    private final DepartmentRepository departmentRepository;
    private final PhiAuditLogRepository auditLogRepository;

    public record BranchDto(String publicId, String code, String name, String city, String state, String gstin, String uhidPrefix) {}
    public record DepartmentDto(String publicId, String code, String name, boolean clinical, boolean active) {}
    public record CreateDepartmentRequest(String code, String name, boolean clinical) {}
    public record AuditLogDto(Long id, Long actorUserId, String actorRole, String action, String resourceType, String resourceId, String ipAddress, Instant occurredAt, Map<String, Object> details) {}

    @Transactional(readOnly = true)
    public List<BranchDto> listBranches() {
        Long orgId = TenantContext.requireOrgId();
        return branchRepository.findByOrgIdAndDeletedAtIsNull(orgId).stream()
                .map(b -> new BranchDto(b.getPublicId(), b.getCode(), b.getName(), b.getCity(), b.getState(), b.getGstin(), b.getUhidPrefix()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DepartmentDto> listDepartments() {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        return departmentRepository.findByOrgIdAndBranchIdAndDeletedAtIsNullOrderByNameAsc(orgId, branchId).stream()
                .map(d -> new DepartmentDto(d.getPublicId(), d.getCode(), d.getName(), d.isClinical(), d.isActive()))
                .toList();
    }

    @Transactional
    public DepartmentDto createDepartment(CreateDepartmentRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        boolean exists = departmentRepository.findByOrgIdAndBranchIdAndDeletedAtIsNullOrderByNameAsc(orgId, branchId)
                .stream().anyMatch(d -> d.getCode().equalsIgnoreCase(req.code().trim()));
        if (exists) {
            throw new ConflictException("DUPLICATE_DEPARTMENT", "error.conflict", "Department code already exists");
        }
        Department dept = new Department();
        dept.setOrgId(orgId);
        dept.setBranchId(branchId);
        dept.setCode(req.code().trim().toUpperCase());
        dept.setName(req.name().trim());
        dept.setClinical(req.clinical());
        dept = departmentRepository.save(dept);
        return new DepartmentDto(dept.getPublicId(), dept.getCode(), dept.getName(), dept.isClinical(), dept.isActive());
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogDto> listAuditLogs(int page, int size) {
        Long orgId = TenantContext.requireOrgId();
        var result = auditLogRepository.findByOrgIdOrderByOccurredAtDesc(orgId, PageRequest.of(page, Math.min(size, 100)))
                .map(a -> new AuditLogDto(
                        a.getId(), a.getActorUserId(), a.getActorRole(),
                        a.getAction().name(), a.getResourceType(), a.getResourceId(),
                        a.getIpAddress(), a.getOccurredAt(), a.getDetails()
                ));
        return PageResponse.from(result);
    }
}
