package com.trentoviva.backend.repository;

import com.trentoviva.backend.model.Booking;
import com.trentoviva.backend.model.BookingStatus;
import com.trentoviva.backend.model.Contract;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class BookingRepository {

    private final JdbcTemplate jdbc;

    public BookingRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<Booking> bookingMapper = (rs, rowNum) -> {
        Booking b = new Booking();
        b.setId(rs.getLong("id"));
        b.setSpaceId(rs.getLong("space_id"));
        b.setCreatorId(rs.getLong("creator_id"));
        b.setStartDate(rs.getString("start_date"));
        b.setEndDate(rs.getString("end_date"));
        b.setTotalDays(rs.getInt("total_days"));
        b.setBaseRentAmount(rs.getDouble("base_amount"));
        b.setCreatorFeeAmount(rs.getDouble("creator_fee"));
        b.setLandlordFeeAmount(rs.getDouble("landlord_fee"));
        b.setTotalCreatorPaid(rs.getDouble("total_charged_amount"));
        b.setNetLandlordPayout(rs.getDouble("landlord_net_payout"));
        BookingStatus rawStatus = BookingStatus.valueOf(rs.getString("status"));
        LocalDate endDate = LocalDate.parse(rs.getString("end_date"));
        if (rawStatus == BookingStatus.PAID && endDate.isBefore(LocalDate.now())) {
            b.setStatus(BookingStatus.COMPLETED);
        } else {
            b.setStatus(rawStatus);
        }
        b.setStripePaymentIntentId(rs.getString("stripe_payment_intent_id"));
        b.setCancellationReason(rs.getString("cancellation_reason"));
        b.setCreatedAt(rs.getString("created_at"));
        b.setUpdatedAt(rs.getString("updated_at"));
        return b;
    };

    private final RowMapper<Contract> contractMapper = (rs, rowNum) -> {
        Contract c = new Contract();
        c.setId(rs.getLong("id"));
        c.setBookingId(rs.getLong("booking_id"));
        c.setContractText(rs.getString("contract_text"));
        c.setOtpCodeHash(rs.getString("otp_code_hash"));
        c.setAcceptedByCreator(rs.getInt("is_accepted") == 1);
        c.setAcceptedAt(rs.getString("accepted_at"));
        c.setCreatorIpAddress(rs.getString("accepted_ip"));
        return c;
    };

    public int expireStalePendingBookings() {
        return jdbc.update("""
            UPDATE bookings
            SET status = 'CANCELLED',
                cancelled_at = COALESCE(cancelled_at, datetime('now')),
                cancellation_reason = COALESCE(cancellation_reason, 'Payment timeout expired'),
                updated_at = datetime('now')
            WHERE status IN ('PENDING_PAYMENT', 'CONTRACT_ACCEPTED')
              AND expires_at IS NOT NULL
              AND expires_at <= datetime('now')
            """);
    }

    public boolean isBookingExpired(Long bookingId) {
        Integer count = jdbc.queryForObject("""
            SELECT COUNT(*) FROM bookings
            WHERE id = ?
              AND status IN ('PENDING_PAYMENT', 'CONTRACT_ACCEPTED')
              AND expires_at IS NOT NULL
              AND expires_at <= datetime('now')
            """, Integer.class, bookingId);
        return count != null && count > 0;
    }

    public boolean existsOverlappingBooking(Long spaceId, String startDate, String endDate) {
        String sql = """
            SELECT COUNT(*) FROM bookings
            WHERE space_id = ?
              AND (
                  status = 'PAID'
                  OR (status IN ('PENDING_PAYMENT', 'CONTRACT_ACCEPTED') AND (expires_at IS NULL OR expires_at > datetime('now')))
              )
              AND start_date <= ?
              AND end_date >= ?
            """;
        Integer count = jdbc.queryForObject(sql, Integer.class, spaceId, endDate, startDate);
        return count != null && count > 0;
    }

    public Booking save(Booking b) {
        String sql = """
            INSERT INTO bookings (
                space_id, creator_id, start_date, end_date, total_days,
                base_amount, creator_fee, landlord_fee,
                total_charged_amount, landlord_net_payout, status, expires_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, datetime('now', '+30 minutes'))
            """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, b.getSpaceId());
            ps.setLong(2, b.getCreatorId());
            ps.setString(3, b.getStartDate());
            ps.setString(4, b.getEndDate());
            ps.setInt(5, b.getTotalDays());
            ps.setDouble(6, b.getBaseRentAmount());
            ps.setDouble(7, b.getCreatorFeeAmount());
            ps.setDouble(8, b.getLandlordFeeAmount());
            ps.setDouble(9, b.getTotalCreatorPaid());
            ps.setDouble(10, b.getNetLandlordPayout());
            ps.setString(11, b.getStatus().name());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null) {
            b.setId(key.longValue());
        }
        return b;
    }

    public Contract saveContract(Contract c) {
        String sql = """
            INSERT INTO contracts (booking_id, contract_text, is_accepted)
            VALUES (?, ?, 0)
            """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, c.getBookingId());
            ps.setString(2, c.getContractText());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null) {
            c.setId(key.longValue());
        }
        return c;
    }

    public Optional<Booking> findById(Long id) {
        return jdbc.query("SELECT * FROM bookings WHERE id = ?", bookingMapper, id)
                .stream().findFirst();
    }

    public Optional<Booking> findByStripePaymentIntentId(String paymentIntentId) {
        return jdbc.query("SELECT * FROM bookings WHERE stripe_payment_intent_id = ?", bookingMapper, paymentIntentId)
                .stream().findFirst();
    }

    public List<Booking> findByCreatorId(Long creatorId) {
        return jdbc.query(
                "SELECT * FROM bookings WHERE creator_id = ? ORDER BY created_at DESC",
                bookingMapper,
                creatorId
        );
    }

    public List<Booking> findByLandlordId(Long landlordId) {
        String sql = """
            SELECT b.* FROM bookings b
            JOIN spaces s ON b.space_id = s.id
            WHERE s.landlord_id = ?
            ORDER BY b.created_at DESC
            """;
        return jdbc.query(sql, bookingMapper, landlordId);
    }

    public Optional<Contract> findContractByBookingId(Long bookingId) {
        return jdbc.query("SELECT * FROM contracts WHERE booking_id = ?", contractMapper, bookingId)
                .stream().findFirst();
    }

    public void saveContractOtpHash(Long bookingId, String otpCodeHash) {
        jdbc.update("UPDATE contracts SET otp_code_hash = ? WHERE booking_id = ?", otpCodeHash, bookingId);
    }

    public void acceptContract(Long bookingId, String ipAddress) {
        jdbc.update("""
            UPDATE contracts
            SET is_accepted = 1,
                accepted_at = datetime('now'),
                accepted_ip = ?
            WHERE booking_id = ?
            """, ipAddress, bookingId);

        jdbc.update("""
            UPDATE bookings
            SET status = 'CONTRACT_ACCEPTED',
                updated_at = datetime('now')
            WHERE id = ?
            """, bookingId);
    }

    public void setPaymentIntent(Long bookingId, String paymentIntentId) {
        jdbc.update("""
            UPDATE bookings
            SET stripe_payment_intent_id = ?,
                updated_at = datetime('now')
            WHERE id = ?
            """, paymentIntentId, bookingId);
    }

    public void upsertPaymentRecord(Long bookingId, String paymentIntentId, double amount, String status) {
        jdbc.update("""
            INSERT INTO payments (booking_id, stripe_payment_intent_id, amount, currency, status)
            VALUES (?, ?, ?, 'EUR', ?)
            ON CONFLICT(booking_id) DO UPDATE SET
                stripe_payment_intent_id = excluded.stripe_payment_intent_id,
                amount = excluded.amount,
                status = excluded.status
            """, bookingId, paymentIntentId, amount, status);
    }

    public void markPaymentSucceeded(String paymentIntentId, String receiptUrl) {
        jdbc.update("""
            UPDATE payments
            SET status = 'SUCCEEDED',
                receipt_url = COALESCE(?, receipt_url),
                paid_at = COALESCE(paid_at, datetime('now'))
            WHERE stripe_payment_intent_id = ?
            """, receiptUrl, paymentIntentId);
    }

    public void markPaymentStatusByIntent(String paymentIntentId, String status) {
        jdbc.update("""
            UPDATE payments
            SET status = ?
            WHERE stripe_payment_intent_id = ?
            """, status, paymentIntentId);
    }

    public void markAsPaid(Long bookingId) {
        jdbc.update("""
            UPDATE bookings
            SET status = 'PAID',
                updated_at = datetime('now')
            WHERE id = ?
            """, bookingId);
    }

    public void cancelBooking(Long bookingId, String reason) {
        jdbc.update("""
            UPDATE bookings
            SET status = 'CANCELLED',
                cancelled_at = COALESCE(cancelled_at, datetime('now')),
                cancellation_reason = ?,
                updated_at = datetime('now')
            WHERE id = ?
            """, reason, bookingId);
    }

    public void refundBooking(Long bookingId, String reason) {
        jdbc.update("""
            UPDATE bookings
            SET status = 'REFUNDED',
                cancelled_at = COALESCE(cancelled_at, datetime('now')),
                cancellation_reason = ?,
                updated_at = datetime('now')
            WHERE id = ?
            """, reason, bookingId);
    }
}
