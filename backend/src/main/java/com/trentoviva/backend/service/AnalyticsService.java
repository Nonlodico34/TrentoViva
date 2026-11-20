package com.trentoviva.backend.service;

import com.trentoviva.backend.dto.AnalyticsDtos.DashboardResponse;
import com.trentoviva.backend.dto.AnalyticsDtos.HeatmapPoint;
import com.trentoviva.backend.dto.AnalyticsDtos.MonthlyTrend;
import com.trentoviva.backend.model.User;
import com.trentoviva.backend.repository.AnalyticsRepository;
import com.trentoviva.backend.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AnalyticsService {

    private final AnalyticsRepository analyticsRepository;
    private final UserRepository userRepository;

    public AnalyticsService(AnalyticsRepository analyticsRepository, UserRepository userRepository) {
        this.analyticsRepository = analyticsRepository;
        this.userRepository = userRepository;
    }

    public DashboardResponse getDashboard(String from, String to) {
        return new DashboardResponse(
                analyticsRepository.countReactivatedSpaces(from, to),
                analyticsRepository.countTotalBookings(from, to),
                analyticsRepository.sumReactivatedDays(from, to),
                analyticsRepository.monthlyTrend(from, to)
        );
    }

    public List<HeatmapPoint> getHeatmap() {
        return analyticsRepository.heatmapPoints();
    }

    public String exportCsv(String from, String to) {
        DashboardResponse d = getDashboard(from, to);
        StringBuilder csv = new StringBuilder("month,bookingsCount\n");
        for (MonthlyTrend m : d.monthlyTrend()) {
            csv.append(m.month()).append(",").append(m.bookingsCount()).append("\n");
        }
        return csv.toString();
    }

    public byte[] generateTaxIncentivesPdf(Long landlordId, int year) {
        User landlord = userRepository.findById(landlordId).orElse(null);
        int days = analyticsRepository.sumLandlordReactivatedDaysForYear(landlordId, year);
        String text = "TrentoViva - Certificazione Agevolazioni Fiscali IMU/TARI | Anno: " + year
                + " | Proprietario: " + (landlord != null ? landlord.getFullName() : "ID " + landlordId)
                + " | Giorni totali di riattivazione commerciale: " + days;
        return BookingService.buildSimplePdf(text);
    }
}
