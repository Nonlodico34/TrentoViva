package com.trentoviva.backend.service;

import com.trentoviva.backend.dto.AnalyticsDtos.DashboardResponse;
import com.trentoviva.backend.dto.AnalyticsDtos.HeatmapPoint;
import com.trentoviva.backend.dto.AnalyticsDtos.MonthlyTrend;
import com.trentoviva.backend.model.User;
import com.trentoviva.backend.repository.AnalyticsRepository;
import com.trentoviva.backend.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnalyticsService {

    private final AnalyticsRepository analyticsRepository;
    private final UserRepository userRepository;
    private final DocumentTemplateService templateService;

    public AnalyticsService(
            AnalyticsRepository analyticsRepository,
            UserRepository userRepository,
            DocumentTemplateService templateService
    ) {
        this.analyticsRepository = analyticsRepository;
        this.userRepository = userRepository;
        this.templateService = templateService;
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

        Map<String, String> vars = new LinkedHashMap<>();
        vars.put("year", String.valueOf(year));
        vars.put("issueDate", LocalDate.now().toString());
        vars.put("ownerName", landlord != null ? landlord.getFullName() : "ID " + landlordId);
        vars.put("taxCode", (landlord != null && landlord.getTaxCodeOrVat() != null) ? landlord.getTaxCodeOrVat() : "N/D");
        vars.put("email", landlord != null ? landlord.getEmail() : "N/D");
        vars.put("reactivatedDays", String.valueOf(days));

        return templateService.renderPdfFromTemplate("reports/tax-incentives.html", vars);
    }
}
