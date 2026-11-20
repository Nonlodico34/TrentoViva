package com.trentoviva.backend.service;

import com.trentoviva.backend.dto.AnalyticsDtos.AnalyticsSummaryResponse;
import com.trentoviva.backend.dto.AnalyticsDtos.NeighborhoodOccupancy;
import com.trentoviva.backend.repository.AnalyticsRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AnalyticsService {

    private final AnalyticsRepository analyticsRepository;

    public AnalyticsService(AnalyticsRepository analyticsRepository) {
        this.analyticsRepository = analyticsRepository;
    }

    public AnalyticsSummaryResponse getSummary() {
        int totalSpaces = analyticsRepository.countAllSpaces();
        int freeSpaces = analyticsRepository.countSpacesByStatus("FREE");
        int pendingSpaces = analyticsRepository.countSpacesByStatus("PENDING_VALIDATION");
        int totalBookings = analyticsRepository.countAllBookings();
        int paidOrCompleted = analyticsRepository.countPaidOrCompletedBookings();
        int activeEvents = analyticsRepository.countActiveEvents();
        double grossVolume = analyticsRepository.sumGrossVolumeEur();

        List<NeighborhoodOccupancy> byNeighborhood = analyticsRepository.occupancyByNeighborhood();
        double avgOccupancy = byNeighborhood.isEmpty()
                ? 0.0
                : Math.round(byNeighborhood.stream()
                        .mapToDouble(NeighborhoodOccupancy::occupancyRate)
                        .average()
                        .orElse(0.0) * 10.0) / 10.0;

        return new AnalyticsSummaryResponse(
                totalSpaces,
                freeSpaces,
                pendingSpaces,
                totalBookings,
                paidOrCompleted,
                activeEvents,
                grossVolume,
                avgOccupancy,
                byNeighborhood,
                analyticsRepository.breakdownByCategory(),
                analyticsRepository.monthlyTrends()
        );
    }
}
