package lk.homestay.dao;

import lk.homestay.model.*;
import lk.homestay.model.enums.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

/** Every method throws DataAccessException on SQL failure. */
public interface PropertyDAO {
    int insert(Property p);
    boolean update(Property p);
    Property findById(int propertyId);
    List<Property> findByHost(int hostId);
    List<Property> searchActiveByLocation(String location);
    List<Property> findAllActiveWithHost();
    boolean updateStatus(int propertyId, PropertyStatus status);
    boolean updatePrice(int propertyId, BigDecimal price);
    List<Facility> findAllFacilities();
    void setFacilities(int propertyId, List<Integer> facilityIds);
    int addPhoto(int propertyId, String photoUrl, boolean cover);
    boolean deletePhoto(int photoId);
    int addUnavailablePeriod(UnavailablePeriod period);
    UnavailablePeriod findUnavailablePeriodById(int unavailableId);
    boolean deleteUnavailablePeriod(int unavailableId);
    List<UnavailablePeriod> findUnavailablePeriods(int propertyId);
}
