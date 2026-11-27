package com.hms.auth.service;

import com.hms.auth.domain.Role;
import com.hms.auth.domain.User;
import com.hms.auth.domain.UserBranchRole;
import com.hms.auth.domain.UserStatus;
import com.hms.auth.dto.AuthResponse;
import com.hms.auth.dto.CreateUserRequest;
import com.hms.auth.dto.UserSummaryResponse;
import com.hms.auth.repository.RoleRepository;
import com.hms.auth.repository.UserBranchRoleRepository;
import com.hms.auth.repository.UserRepository;
import com.hms.shared.audit.PhiAction;
import com.hms.shared.audit.PhiAuditService;
import com.hms.shared.context.TenantContext;
import com.hms.shared.crypto.BlindIndexService;
import com.hms.shared.crypto.FieldEncryptionService;
import com.hms.shared.dto.PageResponse;
import com.hms.shared.exception.ConflictException;
import com.hms.shared.exception.ResourceNotFoundException;
import com.hms.shared.util.PiiMasker;
import com.hms.tenant.domain.Branch;
import com.hms.tenant.repository.BranchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserAdminService {

    private static final String EMAIL_AAD = "users.email";
    private static final String PHONE_AAD = "users.phone";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final BranchRepository branchRepository;
    private final UserBranchRoleRepository userBranchRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final FieldEncryptionService encryptionService;
    private final BlindIndexService blindIndexService;
    private final PhiAuditService auditService;

    @Transactional(readOnly = true)
    public PageResponse<UserSummaryResponse> listUsers(int page, int size) {
        Long orgId = TenantContext.requireOrgId();
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<UserSummaryResponse> mapped = userRepository.findByOrgIdAndDeletedAtIsNull(orgId, pageable)
                .map(user -> toSummary(orgId, user));
        return PageResponse.from(mapped);
    }

    @Transactional
    public UserSummaryResponse createUser(CreateUserRequest request) {
        Long orgId = TenantContext.requireOrgId();
        String username = request.username().trim();
        String emailHash = blindIndexService.hashEmail(orgId, request.email());

        if (userRepository.existsByOrgIdAndUsernameIgnoreCaseAndDeletedAtIsNull(orgId, username)) {
            throw new ConflictException("DUPLICATE_USERNAME", "error.conflict", "Username already exists in organization");
        }
        if (userRepository.existsByOrgIdAndEmailHashAndDeletedAtIsNull(orgId, emailHash)) {
            throw new ConflictException("DUPLICATE_EMAIL", "error.conflict", "Email already exists in organization");
        }

        User user = new User();
        user.setOrgId(orgId);
        user.setUsername(username);
        user.setEmailEnc(encryptionService.encrypt(request.email().trim().toLowerCase(), orgId, EMAIL_AAD));
        user.setEmailHash(emailHash);
        user.setPhoneEnc(encryptionService.encrypt(request.phone().trim(), orgId, PHONE_AAD));
        user.setPhoneHash(blindIndexService.hashPhone(orgId, request.phone()));
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setPasswordChangedAt(Instant.now());
        user.setFullName(request.fullName().trim());
        user.setPreferredLocale(request.preferredLocale() != null ? request.preferredLocale() : "en");
        user.setStatus(UserStatus.ACTIVE);
        user = userRepository.save(user);

        for (CreateUserRequest.BranchRoleAssignment assign : request.branchRoles()) {
            Branch branch = branchRepository.findByOrgIdAndPublicIdAndDeletedAtIsNull(orgId, assign.branchPublicId())
                    .orElseThrow(() -> new ResourceNotFoundException("BRANCH_NOT_FOUND", "Branch not found"));
            Role role = roleRepository.findByCodeWithPermissions(orgId, assign.roleCode())
                    .orElseThrow(() -> new ResourceNotFoundException("ROLE_NOT_FOUND", "Role not found: " + assign.roleCode()));

            UserBranchRole ubr = new UserBranchRole();
            ubr.setOrgId(orgId);
            ubr.setUser(user);
            ubr.setBranch(branch);
            ubr.setRole(role);
            ubr.setDefaultBranch(assign.defaultBranch());
            userBranchRoleRepository.save(ubr);
        }

        auditService.logForCurrentActor(PhiAction.CREATE, "USER", user.getPublicId(), null,
                Map.of("username", user.getUsername()));

        return toSummary(orgId, user);
    }

    @Transactional
    public void updateStatus(String userPublicId, UserStatus newStatus) {
        Long orgId = TenantContext.requireOrgId();
        User user = userRepository.findByOrgIdAndPublicIdAndDeletedAtIsNull(orgId, userPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));
        user.setStatus(newStatus);
        if (newStatus == UserStatus.ACTIVE) {
            user.setFailedLoginAttempts((byte) 0);
            user.setLockedUntil(null);
        }
        userRepository.save(user);

        auditService.logForCurrentActor(PhiAction.UPDATE, "USER", user.getPublicId(), null,
                Map.of("newStatus", newStatus.name()));
    }

    private UserSummaryResponse toSummary(Long orgId, User user) {
        String email = encryptionService.decrypt(user.getEmailEnc(), orgId, EMAIL_AAD);
        String phone = encryptionService.decrypt(user.getPhoneEnc(), orgId, PHONE_AAD);

        List<UserBranchRole> assignments = userBranchRoleRepository
                .findActiveAssignmentsWithPermissions(orgId, user.getId());
        Map<Long, Branch> branches = new LinkedHashMap<>();
        Map<Long, Set<String>> rolesByBranch = new LinkedHashMap<>();
        Set<Long> defaultBranches = new HashSet<>();

        for (UserBranchRole ubr : assignments) {
            branches.putIfAbsent(ubr.getBranch().getId(), ubr.getBranch());
            rolesByBranch.computeIfAbsent(ubr.getBranch().getId(), k -> new HashSet<>()).add(ubr.getRole().getCode());
            if (ubr.isDefaultBranch()) {
                defaultBranches.add(ubr.getBranch().getId());
            }
        }

        List<AuthResponse.BranchAccessDto> branchDtos = branches.values().stream()
                .map(b -> new AuthResponse.BranchAccessDto(
                        b.getPublicId(),
                        b.getCode(),
                        b.getName(),
                        defaultBranches.contains(b.getId()),
                        rolesByBranch.get(b.getId())))
                .toList();

        return new UserSummaryResponse(
                user.getPublicId(),
                user.getUsername(),
                user.getFullName(),
                PiiMasker.maskEmail(email),
                PiiMasker.maskPhone(phone),
                user.getStatus(),
                user.isMfaEnabled(),
                user.getPreferredLocale(),
                user.getLastLoginAt(),
                branchDtos
        );
    }
}
