package com.trentoviva.backend.repository;

import com.trentoviva.backend.dto.SpaceDtos.BookedDateRange;
import com.trentoviva.backend.model.*;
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
public class SpaceRepository {

    private final JdbcTemplate jdbc;

    public SpaceRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<Space> spaceMapper = (rs, rowNum) -> {
        Space s = new Space();
        s.setId(rs.getLong("id"));
        s.setLandlordId(rs.getLong("landlord_id"));
        s.setTitle(rs.getString("title"));
        s.setDescription(rs.getString("description"));
        s.setAddress(rs.getString("address"));
        s.setNeighborhood(rs.getString("neighborhood"));
        s.setLatitude(rs.getDouble("latitude"));
        s.setLongitude(rs.getDouble("longitude"));
        s.setAreaSqm(rs.getDouble("area_sqm"));
        s.setDailyPrice(rs.getDouble("daily_price"));
        s.setCategory(SpaceCategory.valueOf(rs.getString("category")));
        s.setStatus(SpaceStatus.valueOf(rs.getString("status")));
        s.setRejectionReason(rs.getString("rejection_reason"));
        s.setCreatedAt(rs.getString("created_at"));
        s.setUpdatedAt(rs.getString("updated_at"));
        return s;
    };

    private final RowMapper<SpaceMedia> mediaMapper = (rs, rowNum) -> {
        SpaceMedia m = new SpaceMedia();
        m.setId(rs.getLong("id"));
        m.setSpaceId(rs.getLong("space_id"));
        m.setMediaType(MediaType.valueOf(rs.getString("media_type")));
        m.setFileUrl(rs.getString("file_url"));
        m.setFileSizeBytes(rs.getLong("file_size_bytes"));
        m.setUploadedAt(rs.getString("uploaded_at"));
        return m;
    };

    public Space save(Space space) {
        String sql = """
            INSERT INTO spaces (landlord_id, title, description, address, neighborhood, latitude, longitude, area_sqm, daily_price, category, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, space.getLandlordId());
            ps.setString(2, space.getTitle());
            ps.setString(3, space.getDescription());
            ps.setString(4, space.getAddress());
            ps.setString(5, space.getNeighborhood());
            ps.setDouble(6, space.getLatitude());
            ps.setDouble(7, space.getLongitude());
            ps.setDouble(8, space.getAreaSqm());
            ps.setDouble(9, space.getDailyPrice());
            ps.setString(10, space.getCategory().name());
            ps.setString(11, space.getStatus().name());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null) {
            space.setId(key.longValue());
        }
        return space;
    }

    public Optional<Space> findById(Long id) {
        return jdbc.query("SELECT * FROM spaces WHERE id = ?", spaceMapper, id)
                .stream().findFirst();
    }

    public List<Space> findValidatedSpaces(
            Double minArea,
            Double maxArea,
            Double maxPrice,
            SpaceCategory category,
            String startDate,
            String endDate
    ) {
        StringBuilder sql = new StringBuilder("SELECT * FROM spaces s WHERE s.status = 'FREE'");
        List<Object> params = new ArrayList<>();

        if (minArea != null) {
            sql.append(" AND s.area_sqm >= ?");
            params.add(minArea);
        }
        if (maxArea != null) {
            sql.append(" AND s.area_sqm <= ?");
            params.add(maxArea);
        }
        if (maxPrice != null) {
            sql.append(" AND s.daily_price <= ?");
            params.add(maxPrice);
        }
        if (category != null) {
            sql.append(" AND s.category = ?");
            params.add(category.name());
        }
        if (startDate != null && endDate != null) {
            sql.append("""
                 AND NOT EXISTS (
                    SELECT 1 FROM bookings b
                    WHERE b.space_id = s.id
                      AND (b.status = 'PAID' OR (b.status IN ('PENDING_PAYMENT', 'CONTRACT_ACCEPTED') AND (b.expires_at IS NULL OR b.expires_at > datetime('now'))))
                      AND b.start_date <= ?
                      AND b.end_date >= ?
                )
                """);
            params.add(endDate);
            params.add(startDate);
        }

        sql.append(" ORDER BY s.created_at DESC");
        return jdbc.query(sql.toString(), spaceMapper, params.toArray());
    }

    public List<Space> findByStatus(SpaceStatus status) {
        return jdbc.query("SELECT * FROM spaces WHERE status = ? ORDER BY created_at ASC", spaceMapper, status.name());
    }

    public void update(Space space) {
        String sql = """
            UPDATE spaces
            SET title = ?,
                description = ?,
                address = ?,
                neighborhood = ?,
                latitude = ?,
                longitude = ?,
                area_sqm = ?,
                daily_price = ?,
                category = ?,
                status = ?,
                rejection_reason = ?,
                updated_at = datetime('now')
            WHERE id = ?
            """;
        jdbc.update(sql,
                space.getTitle(),
                space.getDescription(),
                space.getAddress(),
                space.getNeighborhood(),
                space.getLatitude(),
                space.getLongitude(),
                space.getAreaSqm(),
                space.getDailyPrice(),
                space.getCategory().name(),
                space.getStatus().name(),
                space.getRejectionReason(),
                space.getId()
        );
    }

    public void updateValidationStatus(Long id, SpaceStatus status, String rejectionReason) {
        String sql = """
            UPDATE spaces
            SET status = ?,
                rejection_reason = ?,
                updated_at = datetime('now')
            WHERE id = ?
            """;
        jdbc.update(sql, status.name(), rejectionReason, id);
    }

    public void deleteById(Long id) {
        jdbc.update("DELETE FROM spaces WHERE id = ?", id);
    }

    public boolean hasActiveOrFutureBookings(Long spaceId) {
        String sql = """
            SELECT COUNT(*) FROM bookings
            WHERE space_id = ?
              AND (status = 'PAID' OR (status IN ('PENDING_PAYMENT', 'CONTRACT_ACCEPTED') AND (expires_at IS NULL OR expires_at > datetime('now'))))
              AND end_date >= date('now')
            """;
        Integer count = jdbc.queryForObject(sql, Integer.class, spaceId);
        return count != null && count > 0;
    }

    public SpaceMedia saveMedia(SpaceMedia media) {
        String sql = """
            INSERT INTO space_media (space_id, media_type, file_url, file_size_bytes)
            VALUES (?, ?, ?, ?)
            """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, media.getSpaceId());
            ps.setString(2, media.getMediaType().name());
            ps.setString(3, media.getFileUrl());
            ps.setLong(4, media.getFileSizeBytes());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null) {
            media.setId(key.longValue());
        }
        return media;
    }

    public Optional<SpaceMedia> findMediaById(Long mediaId) {
        return jdbc.query("SELECT * FROM space_media WHERE id = ?", mediaMapper, mediaId)
                .stream().findFirst();
    }

    public void deleteMediaById(Long mediaId) {
        jdbc.update("DELETE FROM space_media WHERE id = ?", mediaId);
    }

    public List<SpaceMedia> findMediaBySpaceId(Long spaceId) {
        return jdbc.query("SELECT * FROM space_media WHERE space_id = ? ORDER BY id ASC", mediaMapper, spaceId);
    }

    public int countMediaBySpaceAndType(Long spaceId, MediaType type) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM space_media WHERE space_id = ? AND media_type = ?",
                Integer.class,
                spaceId,
                type.name()
        );
        return count != null ? count : 0;
    }

    public List<BookedDateRange> findBookedRanges(Long spaceId) {
        String sql = """
            SELECT start_date, end_date FROM bookings
            WHERE space_id = ?
              AND (status = 'PAID' OR (status IN ('PENDING_PAYMENT', 'CONTRACT_ACCEPTED') AND (expires_at IS NULL OR expires_at > datetime('now'))))
              AND end_date >= date('now')
            ORDER BY start_date ASC
            """;
        return jdbc.query(sql, (rs, rowNum) -> new BookedDateRange(
                rs.getString("start_date"),
                rs.getString("end_date")
        ), spaceId);
    }

    public double getAverageRating(Long spaceId) {
        Double avg = jdbc.queryForObject(
                "SELECT COALESCE(AVG(rating), 0.0) FROM reviews WHERE space_id = ?",
                Double.class,
                spaceId
        );
        return avg != null ? Math.round(avg * 10.0) / 10.0 : 0.0;
    }
}
