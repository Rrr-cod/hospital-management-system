package com.hms.auth.api;

import com.hms.auth.domain.UserStatus;
import com.hms.auth.dto.CreateUserRequest;
import com.hms.auth.dto.UserSummaryResponse;
import com.hms.auth.service.UserAdminService;
import com.hms.shared.dto.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserAdminController {

    private final UserAdminService userAdminService;

    public record UpdateUserStatusRequest(@NotNull UserStatus status) {
    }

    @GetMapping
    @PreAuthorize("hasAuthority('USER_READ')")
    public ResponseEntity<PageResponse<UserSummaryResponse>> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(userAdminService.listUsers(page, size));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('USER_WRITE')")
    public ResponseEntity<UserSummaryResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userAdminService.createUser(request));
    }

    @PatchMapping("/{publicId}/status")
    @PreAuthorize("hasAuthority('USER_WRITE')")
    public ResponseEntity<Void> updateStatus(
            @PathVariable String publicId,
            @Valid @RequestBody UpdateUserStatusRequest request
    ) {
        userAdminService.updateStatus(publicId, request.status());
        return ResponseEntity.noContent().build();
    }
}
