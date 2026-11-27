package com.hms.auth;

import com.hms.auth.domain.Role;
import com.hms.auth.domain.User;
import com.hms.auth.domain.UserBranchRole;
import com.hms.auth.domain.UserStatus;
import com.hms.auth.dto.LoginRequest;
import com.hms.auth.repository.RoleRepository;
import com.hms.auth.repository.UserBranchRoleRepository;
import com.hms.auth.repository.UserRepository;
import com.hms.shared.crypto.BlindIndexService;
import com.hms.shared.crypto.FieldEncryptionService;
import com.hms.support.AbstractIntegrationTest;
import com.hms.tenant.domain.Branch;
import com.hms.tenant.domain.Organization;
import com.hms.tenant.repository.BranchRepository;
import com.hms.tenant.repository.OrganizationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class AuthIntegrationTest extends AbstractIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private OrganizationRepository orgRepository;
    @Autowired private BranchRepository branchRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private UserBranchRoleRepository userBranchRoleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private FieldEncryptionService encryptionService;
    @Autowired private BlindIndexService blindIndexService;

    @Test
    void fullFlywayLoginAndRbacFlowShouldWork() throws Exception {
        Organization org = new Organization();
        org.setCode("TESTCLINIC");
        org.setName("Test Clinic");
        org.setStatus(Organization.OrgStatus.ACTIVE);
        org.setPrimaryContactEmail("admin@test.in");
        org.setPrimaryContactPhone("9800000001");
        org = orgRepository.save(org);

        Branch branch = new Branch();
        branch.setOrgId(org.getId());
        branch.setCode("BR01");
        branch.setName("Main Branch");
        branch.setAddressLine1("MG Road");
        branch.setCity("Pune");
        branch.setState("Maharashtra");
        branch.setPincode("411001");
        branch.setPhone("9800000001");
        branch.setUhidPrefix("TC-PUN");
        branch = branchRepository.save(branch);

        Role adminRole = roleRepository.findByCodeWithPermissions(org.getId(), "HOSPITAL_ADMIN").orElseThrow();

        User user = new User();
        user.setOrgId(org.getId());
        user.setUsername("admin");
        user.setEmailEnc(encryptionService.encrypt("admin@test.in", org.getId(), "users.email"));
        user.setEmailHash(blindIndexService.hashEmail(org.getId(), "admin@test.in"));
        user.setPhoneEnc(encryptionService.encrypt("9800000001", org.getId(), "users.phone"));
        user.setPhoneHash(blindIndexService.hashPhone(org.getId(), "9800000001"));
        user.setPasswordHash(passwordEncoder.encode("Secret@123"));
        user.setFullName("Admin User");
        user.setStatus(UserStatus.ACTIVE);
        user = userRepository.save(user);

        UserBranchRole ubr = new UserBranchRole();
        ubr.setOrgId(org.getId());
        ubr.setUser(user);
        ubr.setBranch(branch);
        ubr.setRole(adminRole);
        ubr.setDefaultBranch(true);
        userBranchRoleRepository.save(ubr);

        var result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("TESTCLINIC", "admin", "Secret@123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AUTHENTICATED"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(cookie().exists("hms_refresh_token"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        String accessToken = objectMapper.readTree(body).get("accessToken").asText();

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].username").value("admin"));
    }
}
