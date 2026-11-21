package com.trentoviva.backend.repository;

import com.trentoviva.backend.model.Event;
import com.trentoviva.backend.model.EventCategory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.*;

@Repository
public class EventRepository {

    private final JdbcTemplate jdbc;

    public EventRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<Event> eventMapper = (rs, rowNum) -> {
        Event e = new Event();
        e.setId(rs.getLong("id"));
        e.setBookingId(rs.getLong("booking_id"));
        e.setCreatorId(rs.getLong("creator_id"));
        e.setSpaceId(rs.getLong("space_id"));
        e.setTitle(rs.getString("title"));
        e.setDescription(rs.getString("description"));
        e.setCategory(EventCategory.valueOf(rs.getString("category")));
        e.setOpeningHours(rs.getString("opening_hours"));
        e.setCoverImageUrl(rs.getString("cover_image_url"));
        e.setActive(rs.getInt("is_active") == 1);
        e.setCreatedAt(rs.getString("created_at"));
        e.setUpdatedAt(rs.getString("updated_at"));
        return e;
    };

    public Event save(Event event) {
        String sql = """
            INSERT INTO events (
                booking_id, creator_id, space_id, title, description,
                category, opening_hours, cover_image_url, is_active
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, event.getBookingId());
            ps.setLong(2, event.getCreatorId());
            ps.setLong(3, event.getSpaceId());
            ps.setString(4, event.getTitle());
            ps.setString(5, event.getDescription());
            ps.setString(6, event.getCategory().name());
            ps.setString(7, event.getOpeningHours());
            ps.setString(8, event.getCoverImageUrl());
            ps.setInt(9, event.isActive() ? 1 : 0);
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null) {
            event.setId(key.longValue());
        }
        return event;
    }

    public void update(Event event) {
        jdbc.update("""
            UPDATE events
            SET title = ?, description = ?, category = ?, opening_hours = ?,
                cover_image_url = ?, updated_at = datetime('now')
            WHERE id = ?
            """,
                event.getTitle(),
                event.getDescription(),
                event.getCategory().name(),
                event.getOpeningHours(),
                event.getCoverImageUrl(),
                event.getId()
        );
    }

    public Optional<Event> findById(Long id) {
        return jdbc.query("SELECT * FROM events WHERE id = ?", eventMapper, id)
                .stream().findFirst();
    }

    public List<Event> findActiveEvents(String date, EventCategory category) {
        StringBuilder sql = new StringBuilder("""
            SELECT e.* FROM events e
            JOIN bookings b ON e.booking_id = b.id
            WHERE e.is_active = 1 AND b.status IN ('PAID', 'COMPLETED')
            """);
        List<Object> params = new ArrayList<>();

        if (category != null) {
            sql.append(" AND e.category = ?");
            params.add(category.name());
        }
        if (date != null && !date.isBlank()) {
            sql.append(" AND b.start_date <= ? AND b.end_date >= ?");
            params.add(date.trim());
            params.add(date.trim());
        }

        sql.append(" ORDER BY b.start_date ASC, e.created_at DESC");
        return jdbc.query(sql.toString(), eventMapper, params.toArray());
    }

    public Map<EventCategory, Integer> findFavoriteCategoryWeights(Long userId) {
        String sql = """
            SELECT e.category, COUNT(*) AS cnt
            FROM favorites f
            JOIN events e ON f.event_id = e.id
            WHERE f.user_id = ?
            GROUP BY e.category
            """;
        Map<EventCategory, Integer> weights = new EnumMap<>(EventCategory.class);
        jdbc.query(sql, rs -> {
            weights.put(EventCategory.valueOf(rs.getString("category")), rs.getInt("cnt"));
        }, userId);
        return weights;
    }

    public Set<String> findFavoriteNeighborhoods(Long userId) {
        String sql = """
            SELECT DISTINCT LOWER(TRIM(s.neighborhood)) AS nb
            FROM favorites f
            JOIN events e ON f.event_id = e.id
            JOIN spaces s ON e.space_id = s.id
            WHERE f.user_id = ? AND s.neighborhood IS NOT NULL AND TRIM(s.neighborhood) <> ''
            """;
        return new HashSet<>(jdbc.queryForList(sql, String.class, userId));
    }

    public Set<Long> findFavoriteEventIds(Long userId) {
        return new HashSet<>(jdbc.queryForList(
                "SELECT event_id FROM favorites WHERE user_id = ?",
                Long.class,
                userId
        ));
    }

    public void addFavorite(Long userId, Long eventId) {
        jdbc.update("INSERT OR IGNORE INTO favorites (user_id, event_id) VALUES (?, ?)", userId, eventId);
    }

    public void removeFavorite(Long userId, Long eventId) {
        jdbc.update("DELETE FROM favorites WHERE user_id = ? AND event_id = ?", userId, eventId);
    }

    public void deactivateByBookingId(Long bookingId) {
        jdbc.update("UPDATE events SET is_active = 0, updated_at = datetime('now') WHERE booking_id = ?", bookingId);
    }
}