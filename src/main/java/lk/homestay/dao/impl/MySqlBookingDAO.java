package lk.homestay.dao.impl;

import lk.homestay.dao.BookingDAO;
import lk.homestay.db.DBConnection;
import lk.homestay.model.Booking;
import lk.homestay.model.enums.BookingStatus;
import lk.homestay.util.DataAccessException;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** SQL for the bookings table. No business rules here; BookingService checks those. */
public class MySqlBookingDAO implements BookingDAO {

    private static final String SELECT_WITH_NAMES =
            "SELECT b.booking_id, b.guest_id, b.property_id, b.check_in_date, b.check_out_date, "
            + "b.number_of_guests, b.booking_status, b.booking_date, b.cancelled_at, b.cancelled_by, "
            + "b.cancellation_reason, p.property_name, g.name AS guest_name, g.phone_number AS guest_phone "
            + "FROM bookings b "
            + "JOIN properties p ON b.property_id = p.property_id "
            + "JOIN users g ON b.guest_id = g.user_id ";

    /** Inserts with the caller's connection so the invoice can join the same transaction. */
    @Override
    public int insert(Booking b, Connection con) {
        String sql = "INSERT INTO bookings (guest_id, property_id, check_in_date, check_out_date, "
                + "number_of_guests, booking_status) VALUES (?, ?, ?, ?, ?, ?)";
        BookingStatus status = b.getBookingStatus() != null ? b.getBookingStatus() : BookingStatus.CONFIRMED;
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, b.getGuestId());
            ps.setInt(2, b.getPropertyId());
            ps.setDate(3, Date.valueOf(b.getCheckInDate()));
            ps.setDate(4, Date.valueOf(b.getCheckOutDate()));
            ps.setInt(5, b.getNumberOfGuests());
            ps.setString(6, status.toDb());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    b.setBookingId(id);
                    b.setBookingStatus(status);
                    return id;
                }
            }
            throw new DataAccessException("Inserting booking returned no id.", null);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert booking.", e);
        }
    }

    @Override
    public Booking findById(int bookingId) {
        String sql = SELECT_WITH_NAMES + "WHERE b.booking_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load booking " + bookingId + ".", e);
        }
    }

    @Override
    public List<Booking> findByGuest(int guestId) {
        String sql = SELECT_WITH_NAMES + "WHERE b.guest_id = ? ORDER BY b.check_in_date, b.booking_id";
        return list(sql, guestId);
    }

    /** status null means every status. */
    @Override
    public List<Booking> findByHost(int hostId, BookingStatus status) {
        String sql = SELECT_WITH_NAMES + "WHERE p.host_id = ? "
                + (status != null ? "AND b.booking_status = ? " : "")
                + "ORDER BY b.check_in_date, b.booking_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, hostId);
            if (status != null) ps.setString(2, status.toDb());
            return readAll(ps);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load host bookings.", e);
        }
    }

    @Override
    public List<Booking> findConfirmedByProperty(int propertyId) {
        String sql = SELECT_WITH_NAMES + "WHERE b.property_id = ? AND b.booking_status = 'confirmed' "
                + "ORDER BY b.check_in_date, b.booking_id";
        return list(sql, propertyId);
    }

    /** Touching dates (one check-out equals the next check-in) do not overlap. */
    @Override
    public boolean hasOverlap(int propertyId, LocalDate checkIn, LocalDate checkOut) {
        String sql = "SELECT COUNT(*) FROM bookings WHERE property_id = ? AND booking_status = 'confirmed' "
                + "AND ? < check_out_date AND ? > check_in_date";
        return countAboveZero(sql, propertyId, checkIn, checkOut);
    }

    @Override
    public boolean isBlocked(int propertyId, LocalDate checkIn, LocalDate checkOut) {
        String sql = "SELECT COUNT(*) FROM property_unavailable_dates WHERE property_id = ? "
                + "AND ? < end_date AND ? > start_date";
        return countAboveZero(sql, propertyId, checkIn, checkOut);
    }

    /** Only a confirmed booking can change; returns true if one row changed. */
    @Override
    public boolean cancel(int bookingId, int cancelledBy, String reason) {
        String sql = "UPDATE bookings SET booking_status = 'cancelled', cancelled_at = NOW(), "
                + "cancelled_by = ?, cancellation_reason = ? "
                + "WHERE booking_id = ? AND booking_status = 'confirmed'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, cancelledBy);
            ps.setString(2, reason);
            ps.setInt(3, bookingId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to cancel booking " + bookingId + ".", e);
        }
    }

    /** Same condition as the daily event ev_complete_past_bookings. */
    @Override
    public int markPastBookingsCompleted() {
        String sql = "UPDATE bookings SET booking_status = 'completed' "
                + "WHERE booking_status = 'confirmed' AND check_out_date < CURDATE()";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to complete past bookings.", e);
        }
    }

    // ---- helpers ----

    private List<Booking> list(String sql, int id) {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return readAll(ps);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load bookings.", e);
        }
    }

    private boolean countAboveZero(String sql, int propertyId, LocalDate checkIn, LocalDate checkOut) {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, propertyId);
            ps.setDate(2, Date.valueOf(checkIn));
            ps.setDate(3, Date.valueOf(checkOut));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to check dates.", e);
        }
    }

    private List<Booking> readAll(PreparedStatement ps) throws SQLException {
        List<Booking> result = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(map(rs));
        }
        return result;
    }

    private Booking map(ResultSet rs) throws SQLException {
        Booking b = new Booking();
        b.setBookingId(rs.getInt("booking_id"));
        b.setGuestId(rs.getInt("guest_id"));
        b.setPropertyId(rs.getInt("property_id"));
        b.setCheckInDate(rs.getDate("check_in_date").toLocalDate());
        b.setCheckOutDate(rs.getDate("check_out_date").toLocalDate());
        b.setNumberOfGuests(rs.getInt("number_of_guests"));
        b.setBookingStatus(BookingStatus.fromDb(rs.getString("booking_status")));
        Timestamp booked = rs.getTimestamp("booking_date");
        if (booked != null) b.setBookingDate(booked.toLocalDateTime());
        Timestamp cancelledAt = rs.getTimestamp("cancelled_at");
        if (cancelledAt != null) b.setCancelledAt(cancelledAt.toLocalDateTime());
        int cancelledBy = rs.getInt("cancelled_by");
        b.setCancelledBy(rs.wasNull() ? null : cancelledBy);
        b.setCancellationReason(rs.getString("cancellation_reason"));
        b.setPropertyName(rs.getString("property_name"));
        b.setGuestName(rs.getString("guest_name"));
        b.setGuestPhone(rs.getString("guest_phone"));
        return b;
    }
}
