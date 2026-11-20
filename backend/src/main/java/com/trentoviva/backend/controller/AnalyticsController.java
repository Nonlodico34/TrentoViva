package com.trentoviva.backend.controller;

import com.trentoviva.backend.dto.AnalyticsDtos.AnalyticsSummaryResponse;
import com.trentoviva.backend.service.AnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('PUBLIC_ENTITY', 'ADMIN')")
    public ResponseEntity<AnalyticsSummaryResponse> summary() {
        return ResponseEntity.ok(analyticsService.getSummary());
    }
}
