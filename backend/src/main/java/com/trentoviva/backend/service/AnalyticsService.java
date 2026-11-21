package com.trentoviva.backend.service;

import com.trentoviva.backend.dto.AnalyticsDtos.DashboardResponse;
import com.trentoviva.backend.dto.AnalyticsDtos.HeatmapPoint;
import com.trentoviva.backend.dto.AnalyticsDtos.MonthlyTrend;
import com.trentoviva.backend.exception.ApiException;
import com.trentoviva.backend.model.User;
import com.trentoviva.backend.repository.AnalyticsRepository;
import com.trentoviva.backend.repository.AnalyticsRepository.TaxContractItem;
import com.trentoviva.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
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
        int days = analyticsRepository.sumLandlordReactivatedDaysForYear(landlordId, year);
        List<TaxContractItem> contracts = analyticsRepository.findLandlordReactivatedContractsForYear(landlordId, year);

        if (days <= 0 || contracts.isEmpty()) {
            throw new ApiException(
                    HttpStatus.NOT_FOUND,
                    "NO_REACTIVATED_DAYS",
                    "No reactivated days or completed contracts found for year " + year
            );
        }

        User landlord = userRepository.findById(landlordId).orElse(null);

        StringBuilder rowsHtml = new StringBuilder();
        for (TaxContractItem item : contracts) {
            rowsHtml.append("<tr>")
                    .append("<td>#").append(item.bookingId()).append("</td>")
                    .append("<td>").append(escapeXml(item.spaceTitle())).append(" - ").append(escapeXml(item.spaceAddress())).append("</td>")
                    .append("<td>").append(escapeXml(item.startDate())).append(" / ").append(escapeXml(item.endDate())).append("</td>")
                    .append("<td>").append(item.totalDays()).append("</td>")
                    .append("<td>EUR ").append(String.format(Locale.ITALIAN, "%.2f", item.baseAmount())).append("</td>")
                    .append("</tr>\n");
        }

        Map<String, String> vars = new LinkedHashMap<>();
        vars.put("year", String.valueOf(year));
        vars.put("issueDate", LocalDate.now().toString());
        vars.put("ownerName", landlord != null ? landlord.getFullName() : "ID " + landlordId);
        vars.put("taxCode", (landlord != null && landlord.getTaxCodeOrVat() != null) ? landlord.getTaxCodeOrVat() : "N/D");
        vars.put("email", landlord != null ? landlord.getEmail() : "N/D");
        vars.put("reactivatedDays", String.valueOf(days));
        vars.put("contractsCount", String.valueOf(contracts.size()));
        vars.put("contractsRowsHtml", rowsHtml.toString());

        return templateService.renderPdfFromTemplate("reports/tax-incentives.html", vars);
    }

    private static String escapeXml(String input) {
        if (input == null) {
            return "";
        }
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}