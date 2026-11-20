package com.trentoviva.backend.controller;

import com.trentoviva.backend.dto.AnalyticsDtos.DashboardResponse;
import com.trentoviva.backend.dto.AnalyticsDtos.HeatmapPoint;
import com.trentoviva.backend.service.AnalyticsService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping(value = "/reports/tax-incentives", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasRole('LANDLORD')")
    public ResponseEntity<byte[]> taxIncentivesReport(
            @RequestParam int year,
            Authentication auth
    ) {
        Long landlordId = (Long) auth.getPrincipal();
        byte[] pdf = analyticsService.generateTaxIncentivesPdf(landlordId, year);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"tax-incentives-" + year + ".pdf\"")
                .body(pdf);
    }

    @GetMapping("/analytics/dashboard")
    @PreAuthorize("hasRole('PUBLIC_ENTITY')")
    public ResponseEntity<DashboardResponse> dashboard(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to
    ) {
        return ResponseEntity.ok(analyticsService.getDashboard(from, to));
    }

    @GetMapping("/analytics/heatmap")
    @PreAuthorize("hasRole('PUBLIC_ENTITY')")
    public ResponseEntity<List<HeatmapPoint>> heatmap() {
        return ResponseEntity.ok(analyticsService.getHeatmap());
    }

    @GetMapping(value = "/analytics/export", produces = "text/csv")
    @PreAuthorize("hasRole('PUBLIC_ENTITY')")
    public ResponseEntity<String> exportCsv(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to
    ) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"trentoviva-analytics.csv\"")
                .body(analyticsService.exportCsv(from, to));
    }
}
