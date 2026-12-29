package lk.homestay.dao.impl;

import lk.homestay.dao.UserDAO;
import lk.homestay.db.DBConnection;
import lk.homestay.model.Administrator;
import lk.homestay.model.Guest;
import lk.homestay.model.Host;
import lk.homestay.model.User;
import lk.homestay.model.enums.AccountStatus;
import lk.homestay.model.enums.Role;
import lk.homestay.util.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * MySQL JDBC implementation of {@link UserDAO} for the {@code users} table.
 */
public class MySqlUserDAO implements UserDAO {

    private static final String SELECT_COLUMNS =
            "user_id, name, email, password, phone_number, nic_number, nationality, role, account_status, created_at";

    @Override
    public User findById(int userId) {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE user_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find user by ID.", e);
        }
    }

    @Override
    public User findByEmail(String email) {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE email = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find user by email.", e);
        }
    }

    @Override
    public boolean emailExists(String email) {
        String sql = "SELECT 1 FROM users WHERE email = ? LIMIT 1";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to check email existence.", e);
        }
    }

    @Override
    public boolean nicExists(String nicNumber) {
        String sql = "SELECT 1 FROM users WHERE nic_number = ? LIMIT 1";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nicNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to check NIC existence.", e);
        }
    }

    @Override
    public int insert(User user) {
        String sql = "INSERT INTO users "
                + "(name, email, password, phone_number, nic_number, nationality, role, account_status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPassword());
            ps.setString(4, user.getPhoneNumber());

            if (user instanceof Host) {
                ps.setString(5, ((Host) user).getNicNumber());
                ps.setNull(6, Types.VARCHAR);
            } else if (user instanceof Guest) {
                ps.setNull(5, Types.VARCHAR);
                ps.setString(6, ((Guest) user).getNationality());
            } else {
                ps.setNull(5, Types.VARCHAR);
                ps.setNull(6, Types.VARCHAR);
            }

            ps.setString(7, user.getRole().toDb());
            AccountStatus status = user.getAccountStatus() != null
                    ? user.getAccountStatus()
                    : AccountStatus.ACTIVE;
            ps.setString(8, status.toDb());

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new DataAccessException("Failed to retrieve generated user ID.", new SQLException("No generated key."));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert user.", e);
        }
    }

    @Override
    public boolean updateProfile(User user) {
        String sql = "UPDATE users SET name = ?, email = ?, phone_number = ?, nic_number = ?, nationality = ? "
                + "WHERE user_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPhoneNumber());

            if (user instanceof Host) {
                ps.setString(4, ((Host) user).getNicNumber());
                ps.setNull(5, Types.VARCHAR);
            } else if (user instanceof Guest) {
                ps.setNull(4, Types.VARCHAR);
                ps.setString(5, ((Guest) user).getNationality());
            } else {
                ps.setNull(4, Types.VARCHAR);
                ps.setNull(5, Types.VARCHAR);
            }

            ps.setInt(6, user.getUserId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update user profile.", e);
        }
    }

    @Override
    public List<User> findAllGuestsAndHosts() {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE role IN (?, ?) ORDER BY user_id";
        List<User> users = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, Role.GUEST.toDb());
            ps.setString(2, Role.HOST.toDb());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(mapRow(rs));
                }
            }
            return users;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load guests and hosts.", e);
        }
    }

    @Override
    public boolean updateStatus(int userId, AccountStatus status) {
        String sql = "UPDATE users SET account_status = ? WHERE user_id = ? AND account_status <> ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status.toDb());
            ps.setInt(2, userId);
            ps.setString(3, status.toDb());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update account status.", e);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        Role role = Role.fromDb(rs.getString("role"));
        User user;
        switch (role) {
            case GUEST:
                Guest guest = new Guest();
                guest.setNationality(rs.getString("nationality"));
                user = guest;
                break;
            case HOST:
                Host host = new Host();
                host.setNicNumber(rs.getString("nic_number"));
                user = host;
                break;
            case ADMIN:
                user = new Administrator();
                break;
            default:
                throw new SQLException("Unsupported user role: " + role);
        }

        user.setUserId(rs.getInt("user_id"));
        user.setName(rs.getString("name"));
        user.setEmail(rs.getString("email"));
        user.setPassword(rs.getString("password"));
        user.setPhoneNumber(rs.getString("phone_number"));
        user.setAccountStatus(AccountStatus.fromDb(rs.getString("account_status")));
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            user.setCreatedAt(createdAt.toLocalDateTime());
        }
        return user;
    }
}
