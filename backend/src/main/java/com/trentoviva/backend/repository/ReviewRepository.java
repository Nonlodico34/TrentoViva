package com.trentoviva.backend.repository;

import com.trentoviva.backend.model.Review;
import com.trentoviva.backend.model.UserRole;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository
public class ReviewRepository {

    private final JdbcTemplate jdbc;

    public ReviewRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<Review> reviewMapper = (rs, rowNum) -> {
        Review r = new Review();
        r.setId(rs.getLong("id"));
        r.setBookingId(rs.getLong("booking_id"));
        r.setAuthorId(rs.getLong("author_id"));
        r.setTargetUserId(rs.getLong("target_user_id"));
        r.setSpaceId(rs.getLong("space_id"));
        r.setAuthorRole(UserRole.valueOf(rs.getString("author_role")));
        r.setRating(rs.getInt("rating"));
        r.setComment(rs.getString("comment"));
        r.setPublicReview(rs.getInt("is_public") == 1);
        r.setCreatedAt(rs.getString("created_at"));
        return r;
    };

    public Optional<Review> findById(Long id) {
        return jdbc.query("SELECT * FROM reviews WHERE id = ?", reviewMapper, id)
                .stream().findFirst();
    }

    public boolean existsByBookingAndAuthor(Long bookingId, Long authorId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM reviews WHERE booking_id = ? AND author_id = ?",
                Integer.class,
                bookingId,
                authorId
        );
        return count != null && count > 0;
    }

    public Review save(Review r) {
        String sql = """
            INSERT INTO reviews (
                booking_id, author_id, target_user_id, space_id,
                author_role, rating, comment, is_public
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, r.getBookingId());
            ps.setLong(2, r.getAuthorId());
            ps.setLong(3, r.getTargetUserId());
            ps.setLong(4, r.getSpaceId());
            ps.setString(5, r.getAuthorRole().name());
            ps.setInt(6, r.getRating());
            ps.setString(7, r.getComment());
            ps.setInt(8, r.isPublicReview() ? 1 : 0);
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null) {
            r.setId(key.longValue());
        }
        return r;
    }

    public List<Review> findBySpaceId(Long spaceId) {
        return jdbc.query(
                "SELECT * FROM reviews WHERE space_id = ? ORDER BY created_at DESC",
                reviewMapper,
                spaceId
        );
    }

    public List<Review> findGivenByUserId(Long authorId) {
        return jdbc.query(
                "SELECT * FROM reviews WHERE author_id = ? AND is_public = 1 ORDER BY created_at DESC",
                reviewMapper,
                authorId
        );
    }

    public List<Review> findReceivedByUserId(Long targetUserId) {
        return jdbc.query(
                "SELECT * FROM reviews WHERE target_user_id = ? AND is_public = 1 ORDER BY created_at DESC",
                reviewMapper,
                targetUserId
        );
    }

    public record RatingSummary(double averageRating, int reviewsCount) {}

    public RatingSummary getPublicRatingSummaryForUser(Long targetUserId) {
        String sql = """
            SELECT COALESCE(AVG(rating), 0.0) AS avg_rating, COUNT(*) AS cnt
            FROM reviews
            WHERE target_user_id = ? AND is_public = 1
            """;
        return jdbc.queryForObject(sql, (rs, rowNum) -> {
            double avg = Math.round(rs.getDouble("avg_rating") * 10.0) / 10.0;
            int cnt = rs.getInt("cnt");
            return new RatingSummary(avg, cnt);
        }, targetUserId);
    }
}