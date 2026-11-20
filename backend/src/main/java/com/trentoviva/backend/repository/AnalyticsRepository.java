package com.trentoviva.backend.repository;

import com.trentoviva.backend.dto.AnalyticsDtos.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class AnalyticsRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public int countSpacesByStatus(String status) {
        Integer v = jdbc.queryForObject("SELECT COUNT(*) FROM spaces WHERE status = ?", Integer.class, status);
        return v != null ? v : 0;
    }

    public int countAllSpaces() {
        Integer v = jdbc.queryForObject("SELECT COUNT(*) FROM spaces", Integer.class);
        return v != null ? v : 0;
    }

    public int countAllBookings() {
        Integer v = jdbc.queryForObject("SELECT COUNT(*) FROM bookings", Integer.class);
        return v != null ? v : 0;
    }

    public int countPaidOrCompletedBookings() {
        Integer v = jdbc.queryForObject(
                "SELECT COUNT(*) FROM bookings WHERE status IN ('PAID', 'COMPLETED')",
                Integer.class
        );
        return v != null ? v : 0;
    }

    public int countActiveEvents() {
        Integer v = jdbc.queryForObject("SELECT COUNT(*) FROM events WHERE is_active = 1", Integer.class);
        return v != null ? v : 0;
    }

    public double sumGrossVolumeEur() {
        Double v = jdbc.queryForObject(
                "SELECT COALESCE(SUM(total_charged_amount), 0.0) FROM bookings WHERE status IN ('PAID', 'COMPLETED')",
                Double.class
        );
        return v != null ? Math.round(v * 100.0) / 100.0 : 0.0;
    }

    public List<NeighborhoodOccupancy> occupancyByNeighborhood() {
        String sql = """
            SELECT
                COALESCE(NULLIF(TRIM(s.neighborhood), ''), 'Centro') AS neighborhood,
                COUNT(DISTINCT s.id) AS total_spaces,
                SUM(CASE WHEN s.status = 'FREE' THEN 1 ELSE 0 END) AS active_spaces,
                COUNT(b.id) AS total_bookings
            FROM spaces s
            LEFT JOIN bookings b ON s.id = b.space_id AND b.status IN ('CONTRACT_ACCEPTED', 'PAID', 'COMPLETED')
            GROUP BY COALESCE(NULLIF(TRIM(s.neighborhood), ''), 'Centro')
            ORDER BY total_spaces DESC
            """;

        return jdbc.query(sql, (rs, rowNum) -> {
            String n = rs.getString("neighborhood");
            int total = rs.getInt("total_spaces");
            int active = rs.getInt("active_spaces");
            int bookings = rs.getInt("total_bookings");
            double rate = total > 0 ? Math.min(100.0, Math.round(((double) bookings / total) * 1000.0) / 10.0) : 0.0;
            return new NeighborhoodOccupancy(n, total, active, bookings, rate);
        });
    }

    public List<CategoryBreakdown> breakdownByCategory() {
        String sql = """
            SELECT
                s.category AS category,
                COUNT(DISTINCT s.id) AS spaces_count,
                COUNT(b.id) AS bookings_count,
                COALESCE(SUM(CASE WHEN b.status IN ('PAID', 'COMPLETED') THEN b.total_charged_amount ELSE 0.0 END), 0.0) AS gross_volume
            FROM spaces s
            LEFT JOIN bookings b ON s.id = b.space_id
            GROUP BY s.category
            ORDER BY s.category ASC
            """;

        return jdbc.query(sql, (rs, rowNum) -> new CategoryBreakdown(
                rs.getString("category"),
                rs.getInt("spaces_count"),
                rs.getInt("bookings_count"),
                Math.round(rs.getDouble("gross_volume") * 100.0) / 100.0
        ));
    }

    public List<MonthlyTrend> monthlyTrends() {
        String sql = """
            SELECT
                strftime('%Y-%m', b.created_at) AS month,
                COUNT(b.id) AS bookings_count,
                COALESCE(SUM(CASE WHEN b.status IN ('PAID', 'COMPLETED') THEN b.total_charged_amount ELSE 0.0 END), 0.0) AS gross_volume
            FROM bookings b
            GROUP BY strftime('%Y-%m', b.created_at)
            ORDER BY month ASC
            """;

        List<MonthlyTrend> trends = jdbc.query(sql, (rs, rowNum) -> {
            String m = rs.getString("month");
            Integer evCount = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM events WHERE strftime('%Y-%m', created_at) = ?",
                    Integer.class,
                    m
            );
            return new MonthlyTrend(
                    m,
                    rs.getInt("bookings_count"),
                    evCount != null ? evCount : 0,
                    Math.round(rs.getDouble("gross_volume") * 100.0) / 100.0
            );
        });
        return trends;
    }
}
