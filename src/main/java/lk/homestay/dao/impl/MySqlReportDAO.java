package lk.homestay.dao.impl;

import lk.homestay.dao.ReportDAO;
import lk.homestay.db.DBConnection;
import lk.homestay.model.Report;
import lk.homestay.model.enums.ReportItemType;
import lk.homestay.model.enums.ReportStatus;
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

public class MySqlReportDAO implements ReportDAO {

    private static final String BASE_SELECT =
            "SELECT rp.report_id, rp.reported_by, rp.reported_item_type, rp.reported_item_id, " +
            "rp.reason, rp.submission_date, rp.report_status, u.name AS reported_by_name " +
            "FROM reports rp " +
            "JOIN users u ON rp.reported_by = u.user_id ";

    @Override
    public int insert(Report r) {
        String sql = "INSERT INTO reports " +
                "(reported_by, reported_item_type, reported_item_id, reason, submission_date, report_status) " +
                "VALUES (?, ?, ?, ?, ?, ?)";
        LocalDateTime submittedAt = (r.getSubmissionDate() != null) ? r.getSubmissionDate() : LocalDateTime.now();
        ReportStatus statusToUse = (r.getReportStatus() != null)
                ? r.getReportStatus() : ReportStatus.PENDING;

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, r.getReportedBy());
            ps.setString(2, r.getReportedItemType().toDb());
            ps.setInt(3, r.getReportedItemId());
            ps.setString(4, r.getReason());
            ps.setTimestamp(5, Timestamp.valueOf(submittedAt));
            ps.setString(6, statusToUse.toDb());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                String msg = "Inserting report failed, no rows affected.";
                throw new DataAccessException(msg, new SQLException(msg));
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int generatedId = keys.getInt(1);
                    r.setReportId(generatedId);
                    r.setSubmissionDate(submittedAt);
                    r.setReportStatus(statusToUse);
                    return generatedId;
                }
            }
            String msg = "Inserting report failed, no ID obtained.";
            throw new DataAccessException(msg, new SQLException(msg));
        } catch (SQLException e) {
            throw new DataAccessException("Database error while submitting report.", e);
        }
    }

    @Override
    public Report findById(int reportId) {
        String sql = BASE_SELECT + "WHERE rp.report_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, reportId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error while finding report.", e);
        }
    }

    @Override
    public List<Report> findByStatus(ReportStatus status) {
        String sql = BASE_SELECT +
                (status == null ? "" : "WHERE rp.report_status = ? ") +
                "ORDER BY rp.submission_date DESC, rp.report_id DESC";
        List<Report> list = new ArrayList<>();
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
            throw new DataAccessException("Database error while loading reports.", e);
        }
    }

    @Override
    public boolean markReviewed(int reportId) {
        String sql = "UPDATE reports SET report_status = ? WHERE report_id = ? AND report_status <> ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, ReportStatus.REVIEWED.toDb());
            ps.setInt(2, reportId);
            ps.setString(3, ReportStatus.REVIEWED.toDb());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Database error while marking report as reviewed.", e);
        }
    }

    private Report mapRow(ResultSet rs) throws SQLException {
        Report r = new Report();
        r.setReportId(rs.getInt("report_id"));
        r.setReportedBy(rs.getInt("reported_by"));
        r.setReportedItemType(ReportItemType.fromDb(rs.getString("reported_item_type")));
        r.setReportedItemId(rs.getInt("reported_item_id"));
        r.setReason(rs.getString("reason"));

        Timestamp subTs = rs.getTimestamp("submission_date");
        if (subTs != null) {
            r.setSubmissionDate(subTs.toLocalDateTime());
        }

        r.setReportStatus(ReportStatus.fromDb(rs.getString("report_status")));
        r.setReportedByName(rs.getString("reported_by_name"));
        return r;
    }
}