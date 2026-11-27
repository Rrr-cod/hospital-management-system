package com.hms.auth.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateUserRequest(
        @NotBlank @Size(min = 3, max = 100)
        String username,

        @NotBlank @Email @Size(max = 255)
        String email,

        @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$", message = "Must be a valid 10-digit Indian mobile number")
        String phone,

        @NotBlank @Size(min = 8, max = 128)
        String password,

        @NotBlank @Size(max = 150)
        String fullName,

        @Pattern(regexp = "^(en|hi|mr)$")
        String preferredLocale,

        @NotEmpty @Valid
        List<BranchRoleAssignment> branchRoles
) {
    public record BranchRoleAssignment(
            @NotBlank String branchPublicId,
            @NotBlank String roleCode,
            boolean defaultBranch
    ) {
    }
}
