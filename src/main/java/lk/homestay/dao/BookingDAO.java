package lk.homestay.dao;

import lk.homestay.model.*;
import lk.homestay.model.enums.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

/** Every method throws DataAccessException on SQL failure. */
public interface BookingDAO {
    int insert(Booking b, Connection con);
    Booking findById(int bookingId);
    List<Booking> findByGuest(int guestId);
    List<Booking> findByHost(int hostId, BookingStatus status);
    List<Booking> findConfirmedByProperty(int propertyId);
    boolean hasOverlap(int propertyId, LocalDate checkIn, LocalDate checkOut);
    boolean isBlocked(int propertyId, LocalDate checkIn, LocalDate checkOut);
    boolean cancel(int bookingId, int cancelledBy, String reason);
    int markPastBookingsCompleted();
}
