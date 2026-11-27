package com.hms.analytics.api;

import com.hms.analytics.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/dashboard/executive")
    @PreAuthorize("hasAuthority('REPORT_READ')")
    public ResponseEntity<AnalyticsService.ExecutiveDashboardDto> executiveDashboard() {
        return ResponseEntity.ok(analyticsService.getExecutiveDashboard());
    }
}
