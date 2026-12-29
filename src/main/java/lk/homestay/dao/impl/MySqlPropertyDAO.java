package lk.homestay.dao.impl;

import lk.homestay.dao.PropertyDAO;
import lk.homestay.db.DBConnection;
import lk.homestay.model.Facility;
import lk.homestay.model.Property;
import lk.homestay.model.PropertyPhoto;
import lk.homestay.model.UnavailablePeriod;
import lk.homestay.model.enums.PropertyStatus;
import lk.homestay.util.DataAccessException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class MySqlPropertyDAO implements PropertyDAO {

    private static final String BASE_PROPERTY_SELECT =
            "SELECT p.property_id, p.host_id, p.property_name, p.location, p.description, "
            + "p.contact_information, p.price_per_night, p.maximum_guests, p.active_status, "
            + "p.created_at, u.name AS host_name, u.phone_number AS host_phone "
            + "FROM properties p "
            + "JOIN users u ON p.host_id = u.user_id ";

    @Override
    public int insert(Property p) {
        String sql = "INSERT INTO properties "
                + "(host_id, property_name, location, description, contact_information, "
                + "price_per_night, maximum_guests, active_status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        String statusValue = (p.getActiveStatus() != null)
                ? p.getActiveStatus().toDb()
                : PropertyStatus.ACTIVE.toDb();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, p.getHostId());
            ps.setString(2, p.getPropertyName());
            ps.setString(3, p.getLocation());
            ps.setString(4, p.getDescription());
            ps.setString(5, p.getContactInformation());
            ps.setBigDecimal(6, p.getPricePerNight());
            ps.setInt(7, p.getMaximumGuests());
            ps.setString(8, statusValue);

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException("Inserting property affected 0 rows.", null);
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    p.setPropertyId(id);
                    return id;
                }
            }
            throw new DataAccessException("Inserting property succeeded without returning a generated ID.", null);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert property.", e);
        }
    }

    @Override
    public boolean update(Property p) {
        String sql = "UPDATE properties SET "
                + "property_name = ?, location = ?, description = ?, contact_information = ?, "
                + "price_per_night = ?, maximum_guests = ?, active_status = ? "
                + "WHERE property_id = ?";
        String statusValue = (p.getActiveStatus() != null)
                ? p.getActiveStatus().toDb()
                : PropertyStatus.ACTIVE.toDb();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, p.getPropertyName());
            ps.setString(2, p.getLocation());
            ps.setString(3, p.getDescription());
            ps.setString(4, p.getContactInformation());
            ps.setBigDecimal(5, p.getPricePerNight());
            ps.setInt(6, p.getMaximumGuests());
            ps.setString(7, statusValue);
            ps.setInt(8, p.getPropertyId());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update property " + p.getPropertyId() + ".", e);
        }
    }

    @Override
    public Property findById(int propertyId) {
        String sql = BASE_PROPERTY_SELECT + "WHERE p.property_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, propertyId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Property property = mapPropertyRow(rs);
                property.setFacilities(findFacilitiesByPropertyId(con, propertyId));
                property.setPhotos(findPhotosByPropertyId(con, propertyId));
                return property;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load property by ID " + propertyId + ".", e);
        }
    }

    @Override
    public List<Property> findByHost(int hostId) {
        String sql = BASE_PROPERTY_SELECT
                + "WHERE p.host_id = ? "
                + "ORDER BY p.property_id ASC";
        List<Property> list = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, hostId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Property property = mapPropertyRow(rs);
                    property.setPhotos(findPhotosByPropertyId(con, property.getPropertyId()));
                    list.add(property);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load properties for host " + hostId + ".", e);
        }
    }

    @Override
    public List<Property> searchActiveByLocation(String location) {
        String sql = BASE_PROPERTY_SELECT
                + "WHERE p.location LIKE ? "
                + "AND p.active_status = 'active' "
                + "AND u.account_status = 'active' "
                + "ORDER BY p.property_name ASC";
        String searchPattern = "%" + (location == null ? "" : location.trim()) + "%";
        List<Property> list = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, searchPattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Property property = mapPropertyRow(rs);
                    property.setPhotos(findPhotosByPropertyId(con, property.getPropertyId()));
                    list.add(property);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to search active properties by location.", e);
        }
    }

    @Override
    public List<Property> findAllActiveWithHost() {
        String sql = BASE_PROPERTY_SELECT
                + "WHERE p.active_status = 'active' "
                + "ORDER BY p.property_id ASC";
        List<Property> list = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapPropertyRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load active properties with host details.", e);
        }
    }

    @Override
    public boolean updateStatus(int propertyId, PropertyStatus status) {
        String sql = "UPDATE properties SET active_status = ? WHERE property_id = ? AND active_status <> ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, status.toDb());
            ps.setInt(2, propertyId);
            ps.setString(3, status.toDb());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update status for property " + propertyId + ".", e);
        }
    }

    @Override
    public boolean updatePrice(int propertyId, BigDecimal price) {
        String sql = "UPDATE properties SET price_per_night = ? WHERE property_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setBigDecimal(1, price);
            ps.setInt(2, propertyId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update price for property " + propertyId + ".", e);
        }
    }

    @Override
    public List<Facility> findAllFacilities() {
        String sql = "SELECT facility_id, facility_name FROM facilities ORDER BY facility_name ASC";
        List<Facility> list = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Facility f = new Facility();
                f.setFacilityId(rs.getInt("facility_id"));
                f.setFacilityName(rs.getString("facility_name"));
                list.add(f);
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load facilities.", e);
        }
    }

    @Override
    public void setFacilities(int propertyId, List<Integer> facilityIds) {
        String deleteSql = "DELETE FROM property_facilities WHERE property_id = ?";
        String insertSql = "INSERT INTO property_facilities (property_id, facility_id) VALUES (?, ?)";

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement delPs = con.prepareStatement(deleteSql)) {
                    delPs.setInt(1, propertyId);
                    delPs.executeUpdate();
                }

                if (facilityIds != null && !facilityIds.isEmpty()) {
                    try (PreparedStatement insPs = con.prepareStatement(insertSql)) {
                        for (Integer facilityId : facilityIds) {
                            insPs.setInt(1, propertyId);
                            insPs.setInt(2, facilityId);
                            insPs.addBatch();
                        }
                        insPs.executeBatch();
                    }
                }

                con.commit();
            } catch (SQLException ex) {
                try {
                    con.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update facilities for property " + propertyId + ".", e);
        }
    }

    @Override
    public int addPhoto(int propertyId, String photoUrl, boolean cover) {
        String sql = "INSERT INTO property_photos (property_id, photo_url, is_cover) VALUES (?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, propertyId);
            ps.setString(2, photoUrl);
            ps.setBoolean(3, cover);

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException("Inserting property photo affected 0 rows.", null);
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new DataAccessException("Inserting property photo succeeded without returning an ID.", null);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to add photo for property " + propertyId + ".", e);
        }
    }

    @Override
    public boolean deletePhoto(int photoId) {
        String sql = "DELETE FROM property_photos WHERE photo_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, photoId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete photo " + photoId + ".", e);
        }
    }

    @Override
    public int addUnavailablePeriod(UnavailablePeriod period) {
        String sql = "INSERT INTO property_unavailable_dates "
                + "(property_id, start_date, end_date, reason) VALUES (?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, period.getPropertyId());
            ps.setDate(2, toSqlDate(period.getStartDate()));
            ps.setDate(3, toSqlDate(period.getEndDate()));
            ps.setString(4, period.getReason());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException("Inserting unavailable period affected 0 rows.", null);
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    period.setUnavailableId(id);
                    return id;
                }
            }
            throw new DataAccessException("Inserting unavailable period succeeded without returning an ID.", null);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to add unavailable period.", e);
        }
    }

    @Override
    public UnavailablePeriod findUnavailablePeriodById(int unavailableId) {
        String sql = "SELECT unavailable_id, property_id, start_date, end_date, reason "
                + "FROM property_unavailable_dates WHERE unavailable_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, unavailableId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return mapUnavailablePeriodRow(rs);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load unavailable period " + unavailableId + ".", e);
        }
    }

    @Override
    public boolean deleteUnavailablePeriod(int unavailableId) {
        String sql = "DELETE FROM property_unavailable_dates WHERE unavailable_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, unavailableId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete unavailable period " + unavailableId + ".", e);
        }
    }

    @Override
    public List<UnavailablePeriod> findUnavailablePeriods(int propertyId) {
        String sql = "SELECT unavailable_id, property_id, start_date, end_date, reason "
                + "FROM property_unavailable_dates "
                + "WHERE property_id = ? "
                + "ORDER BY start_date ASC, unavailable_id ASC";
        List<UnavailablePeriod> list = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, propertyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapUnavailablePeriodRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load unavailable periods for property " + propertyId + ".", e);
        }
    }

    private List<Facility> findFacilitiesByPropertyId(Connection con, int propertyId) throws SQLException {
        String sql = "SELECT f.facility_id, f.facility_name "
                + "FROM facilities f "
                + "JOIN property_facilities pf ON f.facility_id = pf.facility_id "
                + "WHERE pf.property_id = ? "
                + "ORDER BY f.facility_name ASC";
        List<Facility> list = new ArrayList<>();

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, propertyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Facility f = new Facility();
                    f.setFacilityId(rs.getInt("facility_id"));
                    f.setFacilityName(rs.getString("facility_name"));
                    list.add(f);
                }
            }
        }
        return list;
    }

    private List<PropertyPhoto> findPhotosByPropertyId(Connection con, int propertyId) throws SQLException {
        String sql = "SELECT photo_id, property_id, photo_url, is_cover "
                + "FROM property_photos "
                + "WHERE property_id = ? "
                + "ORDER BY is_cover DESC, photo_id ASC";
        List<PropertyPhoto> list = new ArrayList<>();

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, propertyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PropertyPhoto photo = new PropertyPhoto();
                    photo.setPhotoId(rs.getInt("photo_id"));
                    photo.setPropertyId(rs.getInt("property_id"));
                    photo.setPhotoUrl(rs.getString("photo_url"));
                    photo.setCover(rs.getBoolean("is_cover"));
                    list.add(photo);
                }
            }
        }
        return list;
    }

    private Property mapPropertyRow(ResultSet rs) throws SQLException {
        Property p = new Property();
        p.setPropertyId(rs.getInt("property_id"));
        p.setHostId(rs.getInt("host_id"));
        p.setPropertyName(rs.getString("property_name"));
        p.setLocation(rs.getString("location"));
        p.setDescription(rs.getString("description"));
        p.setContactInformation(rs.getString("contact_information"));
        p.setPricePerNight(rs.getBigDecimal("price_per_night"));
        p.setMaximumGuests(rs.getInt("maximum_guests"));
        p.setActiveStatus(PropertyStatus.fromDb(rs.getString("active_status")));
        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) {
            LocalDateTime createdAt = createdTs.toLocalDateTime();
            p.setCreatedAt(createdAt);
        }
        p.setHostName(rs.getString("host_name"));
        p.setHostPhone(rs.getString("host_phone"));
        return p;
    }

    private UnavailablePeriod mapUnavailablePeriodRow(ResultSet rs) throws SQLException {
        UnavailablePeriod period = new UnavailablePeriod();
        period.setUnavailableId(rs.getInt("unavailable_id"));
        period.setPropertyId(rs.getInt("property_id"));
        Date start = rs.getDate("start_date");
        Date end = rs.getDate("end_date");
        if (start != null) {
            period.setStartDate(start.toLocalDate());
        }
        if (end != null) {
            period.setEndDate(end.toLocalDate());
        }
        period.setReason(rs.getString("reason"));
        return period;
    }

    private Date toSqlDate(LocalDate date) {
        return date == null ? null : Date.valueOf(date);
    }
}