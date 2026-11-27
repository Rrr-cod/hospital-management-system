package com.hms.tenant.api;

import com.hms.shared.dto.PageResponse;
import com.hms.tenant.service.TenantAdminService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class TenantAdminController {

    private final TenantAdminService tenantAdminService;

    public record CreateDeptBody(@NotBlank String code, @NotBlank String name, boolean clinical) {}

    @GetMapping("/branches")
    public ResponseEntity<List<TenantAdminService.BranchDto>> listBranches() {
        return ResponseEntity.ok(tenantAdminService.listBranches());
    }

    @GetMapping("/departments")
    public ResponseEntity<List<TenantAdminService.DepartmentDto>> listDepartments() {
        return ResponseEntity.ok(tenantAdminService.listDepartments());
    }

    @PostMapping("/departments")
    @PreAuthorize("hasAuthority('MASTER_WRITE')")
    public ResponseEntity<TenantAdminService.DepartmentDto> createDepartment(@Valid @RequestBody CreateDeptBody body) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tenantAdminService.createDepartment(new TenantAdminService.CreateDepartmentRequest(body.code(), body.name(), body.clinical())));
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasAuthority('AUDIT_READ')")
    public ResponseEntity<PageResponse<TenantAdminService.AuditLogDto>> listAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        return ResponseEntity.ok(tenantAdminService.listAuditLogs(page, size));
    }
}
