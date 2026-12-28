package lk.homestay.dao.impl;

import lk.homestay.dao.ComplaintDAO;
import lk.homestay.db.DBConnection;
import lk.homestay.model.Complaint;
import lk.homestay.model.enums.ComplaintStatus;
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

public class MySqlComplaintDAO implements ComplaintDAO {

    private static final String BASE_SELECT =
            "SELECT c.complaint_id, c.submitted_by, c.category, c.description, " +
            "c.submission_date, c.complaint_status, c.resolution_details, c.resolution_date, " +
            "u.name AS submitted_by_name, u.email AS submitted_by_email " +
            "FROM complaints c " +
            "JOIN users u ON c.submitted_by = u.user_id ";

    @Override
    public int insert(Complaint c) {
        String sql = "INSERT INTO complaints " +
                "(submitted_by, category, description, submission_date, complaint_status, resolution_details, resolution_date) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";
        LocalDateTime submittedAt = (c.getSubmissionDate() != null) ? c.getSubmissionDate() : LocalDateTime.now();
        ComplaintStatus statusToUse = (c.getComplaintStatus() != null)
                ? c.getComplaintStatus() : ComplaintStatus.OPEN;

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, c.getSubmittedBy());
            ps.setString(2, c.getCategory());
            ps.setString(3, c.getDescription());
            ps.setTimestamp(4, Timestamp.valueOf(submittedAt));
            ps.setString(5, statusToUse.toDb());
            ps.setString(6, c.getResolutionDetails());
            if (c.getResolutionDate() != null) {
                ps.setTimestamp(7, Timestamp.valueOf(c.getResolutionDate()));
            } else {
                ps.setNull(7, java.sql.Types.TIMESTAMP);
            }

            int affected = ps.executeUpdate();
            if (affected == 0) {
                String msg = "Inserting complaint failed, no rows affected.";
                throw new DataAccessException(msg, new SQLException(msg));
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int generatedId = keys.getInt(1);
                    c.setComplaintId(generatedId);
                    c.setSubmissionDate(submittedAt);
                    c.setComplaintStatus(statusToUse);
                    return generatedId;
                }
            }
            String msg = "Inserting complaint failed, no ID obtained.";
            throw new DataAccessException(msg, new SQLException(msg));
        } catch (SQLException e) {
            throw new DataAccessException("Database error while submitting complaint.", e);
        }
    }

    @Override
    public Complaint findById(int complaintId) {
        String sql = BASE_SELECT + "WHERE c.complaint_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, complaintId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error while finding complaint.", e);
        }
    }

    @Override
    public List<Complaint> findBySubmitter(int userId) {
        String sql = BASE_SELECT +
                "WHERE c.submitted_by = ? " +
                "ORDER BY c.submission_date DESC, c.complaint_id DESC";
        List<Complaint> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Database error while loading user complaints.", e);
        }
    }

    @Override
    public List<Complaint> findByStatus(ComplaintStatus status) {
        String sql = BASE_SELECT +
                (status == null ? "" : "WHERE c.complaint_status = ? ") +
                "ORDER BY c.submission_date DESC, c.complaint_id DESC";
        List<Complaint> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (status != null) {
                ps.setString(1, status.toDb());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Database error while loading complaints by status.", e);
        }
    }

    @Override
    public boolean resolve(int complaintId, String details) {
        String sql = "UPDATE complaints " +
                "SET complaint_status = ?, resolution_details = ?, resolution_date = NOW() " +
                "WHERE complaint_id = ? AND complaint_status = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, ComplaintStatus.RESOLVED.toDb());
            ps.setString(2, details);
            ps.setInt(3, complaintId);
            ps.setString(4, ComplaintStatus.OPEN.toDb());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Database error while resolving complaint.", e);
        }
    }

    private Complaint mapRow(ResultSet rs) throws SQLException {
        Complaint c = new Complaint();
        c.setComplaintId(rs.getInt("complaint_id"));
        c.setSubmittedBy(rs.getInt("submitted_by"));
        c.setCategory(rs.getString("category"));
        c.setDescription(rs.getString("description"));

        Timestamp subTs = rs.getTimestamp("submission_date");
        if (subTs != null) {
            c.setSubmissionDate(subTs.toLocalDateTime());
        }

        c.setComplaintStatus(ComplaintStatus.fromDb(rs.getString("complaint_status")));
        c.setResolutionDetails(rs.getString("resolution_details"));

        Timestamp resTs = rs.getTimestamp("resolution_date");
        if (resTs != null) {
            c.setResolutionDate(resTs.toLocalDateTime());
        }

        c.setSubmittedByName(rs.getString("submitted_by_name"));
        c.setSubmittedByEmail(rs.getString("submitted_by_email"));
        return c;
    }
}