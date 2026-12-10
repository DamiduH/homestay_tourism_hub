package lk.homestay.dao;

import lk.homestay.model.*;
import lk.homestay.model.enums.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

/** Every method throws DataAccessException on SQL failure. */
public interface ReviewDAO {
    int insert(Review r);
    Review findById(int reviewId);
    boolean existsForBooking(int bookingId);
    List<Review> findVisibleByProperty(int propertyId);
    List<Review> findVisibleByHost(int hostId);
    List<Review> findAll();
    boolean saveHostResponse(int reviewId, String response);
    boolean hide(int reviewId);
}
