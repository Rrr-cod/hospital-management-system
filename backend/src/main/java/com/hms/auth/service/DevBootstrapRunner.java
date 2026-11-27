package com.hms.auth.service;

import com.hms.auth.domain.Role;
import com.hms.auth.domain.User;
import com.hms.auth.domain.UserBranchRole;
import com.hms.auth.domain.UserStatus;
import com.hms.auth.repository.RoleRepository;
import com.hms.auth.repository.UserBranchRoleRepository;
import com.hms.auth.repository.UserRepository;
import com.hms.shared.crypto.BlindIndexService;
import com.hms.shared.crypto.FieldEncryptionService;
import com.hms.tenant.domain.Branch;
import com.hms.tenant.domain.Organization;
import com.hms.tenant.repository.BranchRepository;
import com.hms.tenant.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevBootstrapRunner implements CommandLineRunner {

    private final OrganizationRepository orgRepository;
    private final BranchRepository branchRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final UserBranchRoleRepository userBranchRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final FieldEncryptionService encryptionService;
    private final BlindIndexService blindIndexService;

    @Override
    @Transactional
    public void run(String... args) {
        if (orgRepository.findByCodeIgnoreCaseAndDeletedAtIsNull("SAHYADRI").isPresent()) {
            return;
        }

        Organization org = new Organization();
        org.setCode("SAHYADRI");
        org.setName("Sahyadri Multi-Speciality Hospital");
        org.setLegalName("Sahyadri Healthcare Pvt Ltd");
        org.setPlanTier(Organization.PlanTier.HOSPITAL_PRO);
        org.setStatus(Organization.OrgStatus.ACTIVE);
        org.setPrimaryContactEmail("admin@sahyadri.local");
        org.setPrimaryContactPhone("9823000001");
        org = orgRepository.save(org);

        Branch branch = new Branch();
        branch.setOrgId(org.getId());
        branch.setCode("PUN01");
        branch.setName("Pune Deccan Main");
        branch.setRegistrationNumber("MH-PUN-CE-2026-0041");
        branch.setGstin("27AABCS1429B1Z5");
        branch.setStateCode("27");
        branch.setAddressLine1("1204 JM Road, Deccan Gymkhana");
        branch.setCity("Pune");
        branch.setState("Maharashtra");
        branch.setPincode("411004");
        branch.setPhone("020-25530001");
        branch.setEmail("pune@sahyadri.local");
        branch.setUhidPrefix("SAH-PUN");
        branch = branchRepository.save(branch);

        createSeedUser(org.getId(), branch, "admin", "admin@sahyadri.local", "9823000001", "Hospital Admin", "HOSPITAL_ADMIN");
        createSeedUser(org.getId(), branch, "dr.deshmukh", "deshmukh@sahyadri.local", "9823000002", "Dr. Amit Deshmukh", "DOCTOR");
        createSeedUser(org.getId(), branch, "reception", "desk@sahyadri.local", "9823000003", "Priya Joshi", "RECEPTIONIST");

        log.info("Seeded dev demo org SAHYADRI (users: admin, dr.deshmukh, reception / password: Password@123)");
    }

    private void createSeedUser(Long orgId, Branch branch, String username, String email, String phone, String fullName, String roleCode) {
        Role role = roleRepository.findByCodeWithPermissions(orgId, roleCode)
                .orElseThrow(() -> new IllegalStateException("Missing seeded role: " + roleCode));

        User user = new User();
        user.setOrgId(orgId);
        user.setUsername(username);
        user.setEmailEnc(encryptionService.encrypt(email, orgId, "users.email"));
        user.setEmailHash(blindIndexService.hashEmail(orgId, email));
        user.setPhoneEnc(encryptionService.encrypt(phone, orgId, "users.phone"));
        user.setPhoneHash(blindIndexService.hashPhone(orgId, phone));
        user.setPasswordHash(passwordEncoder.encode("Password@123"));
        user.setFullName(fullName);
        user.setStatus(UserStatus.ACTIVE);
        user = userRepository.save(user);

        UserBranchRole ubr = new UserBranchRole();
        ubr.setOrgId(orgId);
        ubr.setUser(user);
        ubr.setBranch(branch);
        ubr.setRole(role);
        ubr.setDefaultBranch(true);
        userBranchRoleRepository.save(ubr);
    }
}
