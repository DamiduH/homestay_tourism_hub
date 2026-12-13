package lk.homestay.dao.impl;

import lk.homestay.dao.InvoiceDAO;
import lk.homestay.db.DBConnection;
import lk.homestay.model.Invoice;
import lk.homestay.util.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/** SQL for the invoices table. */
public class MySqlInvoiceDAO implements InvoiceDAO {

    /** Inserts with the caller's connection (same transaction as the booking). */
    @Override
    public int insert(Invoice invoice, Connection con) {
        String sql = "INSERT INTO invoices (booking_id, issue_date, number_of_nights, price_per_night, total_amount) "
                + "VALUES (?, ?, ?, ?, ?)";
        LocalDateTime issued = invoice.getIssueDate() != null ? invoice.getIssueDate() : LocalDateTime.now();
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, invoice.getBookingId());
            ps.setTimestamp(2, Timestamp.valueOf(issued));
            ps.setInt(3, invoice.getNumberOfNights());
            ps.setBigDecimal(4, invoice.getPricePerNight());
            ps.setBigDecimal(5, invoice.getTotalAmount());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    invoice.setInvoiceId(id);
                    invoice.setIssueDate(issued);
                    return id;
                }
            }
            throw new DataAccessException("Inserting invoice returned no id.", null);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert invoice.", e);
        }
    }

    @Override
    public Invoice findByBookingId(int bookingId) {
        String sql = "SELECT invoice_id, booking_id, issue_date, number_of_nights, price_per_night, total_amount "
                + "FROM invoices WHERE booking_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Invoice inv = new Invoice();
                inv.setInvoiceId(rs.getInt("invoice_id"));
                inv.setBookingId(rs.getInt("booking_id"));
                Timestamp issued = rs.getTimestamp("issue_date");
                if (issued != null) inv.setIssueDate(issued.toLocalDateTime());
                inv.setNumberOfNights(rs.getInt("number_of_nights"));
                inv.setPricePerNight(rs.getBigDecimal("price_per_night"));
                inv.setTotalAmount(rs.getBigDecimal("total_amount"));
                return inv;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load invoice for booking " + bookingId + ".", e);
        }
    }
}
