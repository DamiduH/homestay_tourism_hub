package lk.homestay.dao.impl;

import lk.homestay.dao.ReviewDAO;
import lk.homestay.db.DBConnection;
import lk.homestay.model.Review;
import lk.homestay.model.enums.ReviewVisibility;
import lk.homestay.util.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class MySqlReviewDAO implements ReviewDAO {

    private static final String BASE_SELECT =
            "SELECT r.review_id, r.guest_id, r.property_id, r.booking_id, r.rating, " +
            "r.comment, r.host_response, r.review_date, r.visibility_status, " +
            "u.name AS guest_name, p.property_name AS property_name " +
            "FROM reviews r " +
            "JOIN users u ON r.guest_id = u.user_id " +
            "JOIN properties p ON r.property_id = p.property_id ";

    @Override
    public int insert(Review r) {
        String sql = "INSERT INTO reviews " +
                "(guest_id, property_id, booking_id, rating, comment, host_response, review_date, visibility_status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        LocalDateTime dateToUse = (r.getReviewDate() != null) ? r.getReviewDate() : LocalDateTime.now();
        ReviewVisibility visibilityToUse = (r.getVisibilityStatus() != null)
                ? r.getVisibilityStatus() : ReviewVisibility.VISIBLE;

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, r.getGuestId());
            ps.setInt(2, r.getPropertyId());
            ps.setInt(3, r.getBookingId());
            ps.setInt(4, r.getRating());
            ps.setString(5, r.getComment());
            ps.setString(6, r.getHostResponse());
            ps.setTimestamp(7, Timestamp.valueOf(dateToUse));
            ps.setString(8, visibilityToUse.toDb());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                String msg = "Inserting review failed, no rows affected.";
                throw new DataAccessException(msg, new SQLException(msg));
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int generatedId = keys.getInt(1);
                    r.setReviewId(generatedId);
                    r.setReviewDate(dateToUse);
                    r.setVisibilityStatus(visibilityToUse);
                    return generatedId;
                }
            }
            String msg = "Inserting review failed, no ID obtained.";
            throw new DataAccessException(msg, new SQLException(msg));
        } catch (SQLException e) {
            throw new DataAccessException("Database error while inserting review.", e);
        }
    }

    @Override
    public Review findById(int reviewId) {
        String sql = BASE_SELECT + "WHERE r.review_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, reviewId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error while finding review.", e);
        }
    }

    @Override
    public boolean existsForBooking(int bookingId) {
        String sql = "SELECT 1 FROM reviews WHERE booking_id = ? LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error while checking existing review.", e);
        }
    }

    @Override
    public List<Review> findVisibleByProperty(int propertyId) {
        String sql = BASE_SELECT +
                "WHERE r.property_id = ? AND r.visibility_status = ? " +
                "ORDER BY r.review_date DESC, r.review_id DESC";
        List<Review> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, propertyId);
            ps.setString(2, ReviewVisibility.VISIBLE.toDb());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Database error while loading property reviews.", e);
        }
    }

    @Override
    public List<Review> findVisibleByHost(int hostId) {
        String sql = BASE_SELECT +
                "WHERE p.host_id = ? AND r.visibility_status = ? " +
                "ORDER BY r.review_date DESC, r.review_id DESC";
        List<Review> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, hostId);
            ps.setString(2, ReviewVisibility.VISIBLE.toDb());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Database error while loading host reviews.", e);
        }
    }

    @Override
    public List<Review> findAll() {
        String sql = BASE_SELECT + "ORDER BY r.review_date DESC, r.review_id DESC";
        List<Review> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Database error while loading all reviews.", e);
        }
    }

    @Override
    public boolean saveHostResponse(int reviewId, String response) {
        String sql = "UPDATE reviews SET host_response = ? WHERE review_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, response);
            ps.setInt(2, reviewId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Database error while saving host response.", e);
        }
    }

    @Override
    public boolean hide(int reviewId) {
        String sql = "UPDATE reviews SET visibility_status = ? WHERE review_id = ? AND visibility_status <> ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, ReviewVisibility.HIDDEN.toDb());
            ps.setInt(2, reviewId);
            ps.setString(3, ReviewVisibility.HIDDEN.toDb());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Database error while hiding review.", e);
        }
    }

    private Review mapRow(ResultSet rs) throws SQLException {
        Review r = new Review();
        r.setReviewId(rs.getInt("review_id"));
        r.setGuestId(rs.getInt("guest_id"));
        r.setPropertyId(rs.getInt("property_id"));
        r.setBookingId(rs.getInt("booking_id"));
        r.setRating(rs.getInt("rating"));
        r.setComment(rs.getString("comment"));
        r.setHostResponse(rs.getString("host_response"));

        Timestamp ts = rs.getTimestamp("review_date");
        if (ts != null) {
            r.setReviewDate(ts.toLocalDateTime());
        }

        r.setVisibilityStatus(ReviewVisibility.fromDb(rs.getString("visibility_status")));
        r.setGuestName(rs.getString("guest_name"));
        r.setPropertyName(rs.getString("property_name"));
        return r;
    }
}