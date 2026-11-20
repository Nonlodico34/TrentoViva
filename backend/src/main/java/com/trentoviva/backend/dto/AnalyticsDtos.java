package com.trentoviva.backend.dto;

import java.util.List;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record NeighborhoodOccupancy(
            String neighborhood,
            int totalSpaces,
            int activeSpaces,
            int totalBookings,
            double occupancyRate
    ) {}

    public record CategoryBreakdown(
            String category,
            int spacesCount,
            int bookingsCount,
            double grossVolumeEur
    ) {}

    public record MonthlyTrend(
            String month,
            int bookingsCount,
            int eventsCount,
            double grossVolumeEur
    ) {}

    public record AnalyticsSummaryResponse(
            int totalSpaces,
            int freeSpaces,
            int pendingSpaces,
            int totalBookings,
            int paidOrCompletedBookings,
            int activeEvents,
            double totalGrossVolumeEur,
            double averageOccupancyRate,
            List<NeighborhoodOccupancy> byNeighborhood,
            List<CategoryBreakdown> byCategory,
            List<MonthlyTrend> monthlyTrends
    ) {}
}
