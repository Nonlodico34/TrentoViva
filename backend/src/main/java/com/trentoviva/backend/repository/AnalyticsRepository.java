package com.trentoviva.backend.repository;

import com.trentoviva.backend.dto.AnalyticsDtos.HeatmapPoint;
import com.trentoviva.backend.dto.AnalyticsDtos.MonthlyTrend;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
public class AnalyticsRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public int countReactivatedSpaces(String from, String to) {
        StringBuilder sql = new StringBuilder("""
            SELECT COUNT(DISTINCT space_id) FROM bookings
            WHERE status IN ('PAID', 'COMPLETED')
            """);
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, from, to);
        Integer v = jdbc.queryForObject(sql.toString(), Integer.class, params.toArray());
        return v != null ? v : 0;
    }

    public int countTotalBookings(String from, String to) {
        StringBuilder sql = new StringBuilder("""
            SELECT COUNT(*) FROM bookings
            WHERE status IN ('PAID', 'COMPLETED')
            """);
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, from, to);
        Integer v = jdbc.queryForObject(sql.toString(), Integer.class, params.toArray());
        return v != null ? v : 0;
    }

    public int sumReactivatedDays(String from, String to) {
        StringBuilder sql = new StringBuilder("""
            SELECT COALESCE(SUM(total_days), 0) FROM bookings
            WHERE status IN ('PAID', 'COMPLETED')
            """);
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, from, to);
        Integer v = jdbc.queryForObject(sql.toString(), Integer.class, params.toArray());
        return v != null ? v : 0;
    }

    public List<MonthlyTrend> monthlyTrend(String from, String to) {
        StringBuilder sql = new StringBuilder("""
            SELECT strftime('%Y-%m', start_date) AS month, COUNT(*) AS bookings_count
            FROM bookings
            WHERE status IN ('PAID', 'COMPLETED')
            """);
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, from, to);
        sql.append(" GROUP BY strftime('%Y-%m', start_date) ORDER BY month ASC");

        return jdbc.query(sql.toString(), (rs, rowNum) -> new MonthlyTrend(
                rs.getString("month"),
                rs.getInt("bookings_count")
        ), params.toArray());
    }

    public List<HeatmapPoint> heatmapPoints() {
        String sql = """
            SELECT
                COALESCE(NULLIF(TRIM(s.neighborhood), ''), 'Centro') AS neighborhood,
                AVG(s.latitude) AS lat,
                AVG(s.longitude) AS lng,
                COUNT(b.id) AS weight
            FROM spaces s
            LEFT JOIN bookings b ON s.id = b.space_id AND b.status IN ('PAID', 'COMPLETED')
            GROUP BY COALESCE(NULLIF(TRIM(s.neighborhood), ''), 'Centro')
            """;

        return jdbc.query(sql, (rs, rowNum) -> new HeatmapPoint(
                rs.getString("neighborhood"),
                rs.getDouble("lat"),
                rs.getDouble("lng"),
                Math.max(1, rs.getInt("weight"))
        ));
    }

    public int sumLandlordReactivatedDaysForYear(Long landlordId, int year) {
        String yearPrefix = year + "-%";
        Integer v = jdbc.queryForObject("""
            SELECT COALESCE(SUM(b.total_days), 0)
            FROM bookings b
            JOIN spaces s ON b.space_id = s.id
            WHERE s.landlord_id = ?
              AND b.status IN ('PAID', 'COMPLETED')
              AND b.start_date LIKE ?
            """, Integer.class, landlordId, yearPrefix);
        return v != null ? v : 0;
    }

    private void appendDateRange(StringBuilder sql, List<Object> params, String from, String to) {
        if (from != null && !from.isBlank()) {
            sql.append(" AND start_date >= ?");
            params.add(from.trim());
        }
        if (to != null && !to.isBlank()) {
            sql.append(" AND end_date <= ?");
            params.add(to.trim());
        }
    }
    public record TaxContractItem(
            long bookingId,
            String spaceTitle,
            String spaceAddress,
            String startDate,
            String endDate,
            int totalDays,
            double baseAmount
    ) {}

    public List<TaxContractItem> findLandlordReactivatedContractsForYear(Long landlordId, int year) {
        String yearPrefix = year + "-%";
        return jdbc.query("""
            SELECT b.id AS booking_id,
                   s.title AS space_title,
                   s.address AS space_address,
                   b.start_date,
                   b.end_date,
                   b.total_days,
                   b.base_amount
            FROM bookings b
            JOIN spaces s ON b.space_id = s.id
            WHERE s.landlord_id = ?
              AND b.status IN ('PAID', 'COMPLETED')
              AND b.start_date LIKE ?
            ORDER BY b.start_date ASC
            """, (rs, rowNum) -> new TaxContractItem(
                rs.getLong("booking_id"),
                rs.getString("space_title"),
                rs.getString("space_address"),
                rs.getString("start_date"),
                rs.getString("end_date"),
                rs.getInt("total_days"),
                rs.getDouble("base_amount")
        ), landlordId, yearPrefix);
    }
}