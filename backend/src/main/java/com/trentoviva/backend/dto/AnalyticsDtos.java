package com.trentoviva.backend.dto;

import java.util.List;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record MonthlyTrend(
            String month,
            int bookingsCount
    ) {}

    public record DashboardResponse(
            int reactivatedSpacesCount,
            int totalBookings,
            int totalReactivatedDays,
            List<MonthlyTrend> monthlyTrend
    ) {}

    public record HeatmapPoint(
            String neighborhood,
            double latitude,
            double longitude,
            int weight
    ) {}
}
