package com.hms.auth.security;

import com.hms.shared.context.CurrentUser;
import com.hms.shared.context.TenantContext;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String HEADER_BRANCH_ID = "X-Branch-Id";

    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(7);
        try {
            Claims claims = jwtService.parseAndValidate(token);
            if (!"ACCESS".equals(claims.get("typ", String.class))) {
                filterChain.doFilter(request, response);
                return;
            }

            Long userId = claims.get("uid", Number.class).longValue();
            UUID userPublicId = UUID.fromString(claims.getSubject());
            Long orgId = claims.get("orgId", Number.class).longValue();
            Long defaultBranchId = claims.get("defaultBranchId", Number.class).longValue();
            Map<String, Long> branchMap = jwtService.extractBranchMap(claims);
            Set<String> roles = jwtService.extractStringSet(claims, "roles");
            Set<String> permissions = jwtService.extractStringSet(claims, "perms");
            String locale = claims.get("locale", String.class);

            Long activeBranchId = resolveActiveBranch(request, defaultBranchId, branchMap);
            if (activeBranchId == null) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or unauthorized branch header");
                return;
            }

            CurrentUser currentUser = new CurrentUser(
                    userId,
                    userPublicId,
                    orgId,
                    activeBranchId,
                    new HashSet<>(branchMap.values()),
                    roles,
                    permissions,
                    locale != null ? locale : "en"
            );

            List<GrantedAuthority> authorities = new ArrayList<>();
            roles.forEach(r -> authorities.add(new SimpleGrantedAuthority("ROLE_" + r)));
            permissions.forEach(p -> authorities.add(new SimpleGrantedAuthority(p)));

            var authentication = new UsernamePasswordAuthenticationToken(currentUser, null, authorities);
            SecurityContextHolder.getContext().setAuthentication(authentication);
            TenantContext.setCurrentUser(currentUser);
        } catch (Exception ex) {
            log.debug("JWT validation failed: {}", ex.getMessage());
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }

    private Long resolveActiveBranch(HttpServletRequest request, Long defaultBranchId, Map<String, Long> branchMap) {
        String requestedBranchPublicId = request.getHeader(HEADER_BRANCH_ID);
        if (requestedBranchPublicId == null || requestedBranchPublicId.isBlank()) {
            return defaultBranchId;
        }
        return branchMap.get(requestedBranchPublicId.trim());
    }
}
