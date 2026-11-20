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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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

    public Optional<Event> findById(Long id) {
        return jdbc.query("SELECT * FROM events WHERE id = ?", eventMapper, id)
                .stream().findFirst();
    }

    public List<Event> findActiveEvents(EventCategory category, String neighborhood, String queryText) {
        StringBuilder sql = new StringBuilder("""
            SELECT e.* FROM events e
            JOIN spaces s ON e.space_id = s.id
            WHERE e.is_active = 1
            """);
        List<Object> params = new ArrayList<>();

        if (category != null) {
            sql.append(" AND e.category = ?");
            params.add(category.name());
        }
        if (neighborhood != null && !neighborhood.isBlank()) {
            sql.append(" AND LOWER(s.neighborhood) LIKE LOWER(?)");
            params.add("%" + neighborhood.trim() + "%");
        }
        if (queryText != null && !queryText.isBlank()) {
            sql.append(" AND (LOWER(e.title) LIKE LOWER(?) OR LOWER(e.description) LIKE LOWER(?))");
            String pattern = "%" + queryText.trim() + "%";
            params.add(pattern);
            params.add(pattern);
        }

        sql.append(" ORDER BY e.created_at DESC");
        return jdbc.query(sql.toString(), eventMapper, params.toArray());
    }

    public void addFavorite(Long userId, Long eventId) {
        jdbc.update("INSERT OR IGNORE INTO favorites (user_id, event_id) VALUES (?, ?)", userId, eventId);
    }

    public void removeFavorite(Long userId, Long eventId) {
        jdbc.update("DELETE FROM favorites WHERE user_id = ? AND event_id = ?", userId, eventId);
    }

    public List<Event> findFavoritesByUserId(Long userId) {
        String sql = """
            SELECT e.* FROM events e
            JOIN favorites f ON e.id = f.event_id
            WHERE f.user_id = ?
            ORDER BY f.created_at DESC
            """;
        return jdbc.query(sql, eventMapper, userId);
    }
}
