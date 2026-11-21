package com.trentoviva.backend.repository;

import com.trentoviva.backend.model.User;
import com.trentoviva.backend.model.UserRole;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Optional;

@Repository
public class UserRepository {

    private final JdbcTemplate jdbc;

    public UserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<User> userMapper = (rs, rowNum) -> {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setOauthProvider(rs.getString("oauth_provider"));
        u.setOauthId(rs.getString("oauth_id"));
        u.setRole(UserRole.valueOf(rs.getString("role")));
        u.setFullName(rs.getString("full_name"));
        u.setPhone(rs.getString("phone"));
        u.setBio(rs.getString("bio"));
        u.setAvatarUrl(rs.getString("avatar_url"));
        u.setTaxCodeOrVat(rs.getString("tax_code_or_vat"));
        u.setDeleted(rs.getInt("is_deleted") == 1);
        u.setCreatedAt(rs.getString("created_at"));
        u.setUpdatedAt(rs.getString("updated_at"));
        return u;
    };

    public Optional<User> findByEmail(String email) {
        return jdbc.query("SELECT * FROM users WHERE email = ? AND is_deleted = 0", userMapper, email)
                .stream().findFirst();
    }

    public Optional<User> findById(Long id) {
        return jdbc.query("SELECT * FROM users WHERE id = ? AND is_deleted = 0", userMapper, id)
                .stream().findFirst();
    }

    public boolean existsByEmail(String email) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE email = ? AND is_deleted = 0", Integer.class, email);
        return count != null && count > 0;
    }

    public Optional<User> findByOauthId(String provider, String oauthId) {
        return jdbc.query(
                "SELECT * FROM users WHERE oauth_provider = ? AND oauth_id = ? AND is_deleted = 0",
                userMapper,
                provider,
                oauthId
        ).stream().findFirst();
    }

    public User save(User user) {
        String sql = """
            INSERT INTO users (email, password_hash, oauth_provider, oauth_id, role, full_name, phone, avatar_url, tax_code_or_vat)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, user.getEmail());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getOauthProvider() != null ? user.getOauthProvider() : "LOCAL");
            ps.setString(4, user.getOauthId());
            ps.setString(5, user.getRole().name());
            ps.setString(6, user.getFullName());
            ps.setString(7, user.getPhone());
            ps.setString(8, user.getAvatarUrl());
            ps.setString(9, user.getTaxCodeOrVat());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null) {
            user.setId(key.longValue());
        }
        return user;
    }

    public void updateProfile(Long userId, String fullName, String phone, String bio, String avatarUrl, String taxCodeOrVat) {
        String sql = """
            UPDATE users
            SET full_name = COALESCE(?, full_name),
                phone = COALESCE(?, phone),
                bio = COALESCE(?, bio),
                avatar_url = COALESCE(?, avatar_url),
                tax_code_or_vat = COALESCE(?, tax_code_or_vat),
                updated_at = datetime('now')
            WHERE id = ? AND is_deleted = 0
            """;
        jdbc.update(sql, fullName, phone, bio, avatarUrl, taxCodeOrVat, userId);
    }

    public void anonymizeUser(Long userId) {
        String sql = """
            UPDATE users
            SET email = 'deleted_' || id || '@anonymized.local',
                password_hash = NULL,
                oauth_id = NULL,
                full_name = 'Deleted User',
                phone = NULL,
                bio = NULL,
                avatar_url = NULL,
                tax_code_or_vat = NULL,
                is_deleted = 1,
                updated_at = datetime('now')
            WHERE id = ?
            """;
        jdbc.update(sql, userId);
    }
}
