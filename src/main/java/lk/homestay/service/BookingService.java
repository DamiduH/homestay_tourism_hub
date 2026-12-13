package lk.homestay.service;

import lk.homestay.dao.BookingDAO;
import lk.homestay.dao.InvoiceDAO;
import lk.homestay.dao.PropertyDAO;
import lk.homestay.dao.UserDAO;
import lk.homestay.dao.impl.MySqlBookingDAO;
import lk.homestay.dao.impl.MySqlInvoiceDAO;
import lk.homestay.dao.impl.MySqlPropertyDAO;
import lk.homestay.dao.impl.MySqlUserDAO;
import lk.homestay.db.DBConnection;
import lk.homestay.model.Booking;
import lk.homestay.model.Invoice;
import lk.homestay.model.Property;
import lk.homestay.model.User;
import lk.homestay.model.enums.AccountStatus;
import lk.homestay.model.enums.BookingStatus;
import lk.homestay.model.enums.PropertyStatus;
import lk.homestay.model.enums.Role;
import lk.homestay.util.DataAccessException;
import lk.homestay.util.Session;
import lk.homestay.util.ValidationException;
import lk.homestay.util.Validator;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Booking and invoice rules (US5, US6, US7, US9, US16, US17, US19).
 * Direct booking: a new booking is confirmed at once and its invoice is created in the same transaction.
 * The current user always comes from Session.
 */
public class BookingService {
    private static final int MAX_REASON_LENGTH = 255;

    private final BookingDAO bookingDAO;
    private final InvoiceDAO invoiceDAO;
    private final PropertyDAO propertyDAO;
    private final UserDAO userDAO;

    public BookingService() {
        this(new MySqlBookingDAO(), new MySqlInvoiceDAO(), new MySqlPropertyDAO(), new MySqlUserDAO());
    }

    public BookingService(BookingDAO bookingDAO, InvoiceDAO invoiceDAO, PropertyDAO propertyDAO, UserDAO userDAO) {
        this.bookingDAO = bookingDAO;
        this.invoiceDAO = invoiceDAO;
        this.propertyDAO = propertyDAO;
        this.userDAO = userDAO;
    }

    // ---- 9.1 Create booking ----

    public Booking createBooking(int propertyId, LocalDate checkIn, LocalDate checkOut, int numberOfGuests)
            throws ValidationException {
        Session.requireRole(Role.GUEST);
        if (checkIn == null || checkOut == null) {
            throw new ValidationException("Please choose check-in and check-out dates.");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new ValidationException("Check-in date cannot be in the past.");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new ValidationException("Check-out date must be after check-in date.");
        }
        if (numberOfGuests < 1) {
            throw new ValidationException("Number of guests must be at least 1.");
        }
        Property property = propertyDAO.findById(propertyId);
        if (property == null || property.getActiveStatus() != PropertyStatus.ACTIVE || !isActiveUser(property.getHostId())) {
            throw new ValidationException("This property is not available for booking.");
        }
        if (numberOfGuests > property.getMaximumGuests()) {
            throw new ValidationException("This property allows a maximum of " + property.getMaximumGuests() + " guests.");
        }
        if (bookingDAO.hasOverlap(propertyId, checkIn, checkOut)) {
            throw new ValidationException("The property is already booked for some of these dates.");
        }
        if (bookingDAO.isBlocked(propertyId, checkIn, checkOut)) {
            throw new ValidationException("The host has marked some of these dates as unavailable.");
        }

        Booking booking = new Booking();
        booking.setGuestId(Session.currentUserId());
        booking.setPropertyId(propertyId);
        booking.setCheckInDate(checkIn);
        booking.setCheckOutDate(checkOut);
        booking.setNumberOfGuests(numberOfGuests);
        booking.setBookingStatus(BookingStatus.CONFIRMED);
        booking.setPropertyName(property.getPropertyName());

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                bookingDAO.insert(booking, con);
                Invoice invoice = Invoice.generateFor(booking, property.getPricePerNight());
                invoiceDAO.insert(invoice, con);
                con.commit();
            } catch (RuntimeException e) {
                con.rollback();
                booking.setBookingId(0);
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (DataAccessException e) {
            if (e.isRuleViolation()) {
                throw new ValidationException(e.getUserMessage());
            }
            throw e;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to save the booking.", e);
        }
        return booking;
    }

    // ---- 9.2 Cancel ----

    public void cancelAsGuest(int bookingId, String reason) throws ValidationException {
        Session.requireRole(Role.GUEST);
        Booking booking = requireBooking(bookingId);
        if (booking.getGuestId() != Session.currentUserId()) {
            throw new ValidationException("You can only cancel your own bookings.");
        }
        cancel(booking, reason);
    }

    public void cancelAsHost(int bookingId, String reason) throws ValidationException {
        Session.requireRole(Role.HOST);
        Booking booking = requireBooking(bookingId);
        Property property = propertyDAO.findById(booking.getPropertyId());
        if (property == null || property.getHostId() != Session.currentUserId()) {
            throw new ValidationException("You can only cancel bookings for your own properties.");
        }
        cancel(booking, reason);
    }

    private void cancel(Booking booking, String reason) throws ValidationException {
        if (booking.getBookingStatus() != BookingStatus.CONFIRMED) {
            throw new ValidationException("Only confirmed bookings can be cancelled.");
        }
        if (!LocalDate.now().isBefore(booking.getCheckInDate())) {
            throw new ValidationException("Bookings can only be cancelled before the check-in date.");
        }
        if (Validator.isBlank(reason)) {
            throw new ValidationException("Please enter a reason for cancelling.");
        }
        String trimmed = reason.trim();
        if (trimmed.length() > MAX_REASON_LENGTH) {
            throw new ValidationException("The reason must be 255 characters or fewer.");
        }
        try {
            if (!bookingDAO.cancel(booking.getBookingId(), Session.currentUserId(), trimmed)) {
                // Someone else changed it between the check and the update.
                throw new ValidationException("Only confirmed bookings can be cancelled.");
            }
        } catch (DataAccessException e) {
            if (e.isRuleViolation()) {
                throw new ValidationException(e.getUserMessage());
            }
            throw e;
        }
    }

    // ---- 9.3 Read methods ----

    public Booking getBooking(int bookingId) throws ValidationException {
        Session.requireRole(Role.GUEST, Role.HOST);
        Booking booking = bookingDAO.findById(bookingId);
        if (booking == null || !canAccess(booking)) {
            throw new ValidationException("You do not have access to this booking.");
        }
        return booking;
    }

    public Invoice getInvoice(int bookingId) throws ValidationException {
        getBooking(bookingId);
        Invoice invoice = invoiceDAO.findByBookingId(bookingId);
        if (invoice == null) {
            throw new ValidationException("No invoice was found for this booking.");
        }
        return invoice;
    }

    /** Current guest's bookings, all statuses, oldest check-in first. */
    public List<Booking> getMyBookingHistory() throws ValidationException {
        Session.requireRole(Role.GUEST);
        return orEmpty(bookingDAO.findByGuest(Session.currentUserId()));
    }

    /** Confirmed bookings on the current host's properties, with guest name and phone. */
    public List<Booking> getHostUpcomingBookings() throws ValidationException {
        Session.requireRole(Role.HOST);
        return orEmpty(bookingDAO.findByHost(Session.currentUserId(), BookingStatus.CONFIRMED));
    }

    /** Completed bookings on the current host's properties. */
    public List<Booking> getHostCompletedBookings() throws ValidationException {
        Session.requireRole(Role.HOST);
        return orEmpty(bookingDAO.findByHost(Session.currentUserId(), BookingStatus.COMPLETED));
    }

    /** Confirmed bookings of one property, used to show booked dates. Open to any role. */
    public List<Booking> getConfirmedBookings(int propertyId) {
        return orEmpty(bookingDAO.findConfirmedByProperty(propertyId));
    }

    /** Marks confirmed bookings whose check-out has passed as completed. Called once by Main. */
    public int completePastBookings() {
        return bookingDAO.markPastBookingsCompleted();
    }

    // ---- helpers ----

    private Booking requireBooking(int bookingId) throws ValidationException {
        Booking booking = bookingDAO.findById(bookingId);
        if (booking == null) {
            throw new ValidationException("Booking not found.");
        }
        return booking;
    }

    private boolean canAccess(Booking booking) {
        int me = Session.currentUserId();
        if (Session.currentRole() == Role.GUEST) {
            return booking.getGuestId() == me;
        }
        Property property = propertyDAO.findById(booking.getPropertyId());
        return property != null && property.getHostId() == me;
    }

    private boolean isActiveUser(int userId) {
        User user = userDAO.findById(userId);
        return user != null && user.getAccountStatus() == AccountStatus.ACTIVE;
    }

    private static List<Booking> orEmpty(List<Booking> list) {
        return list != null ? list : new ArrayList<>();
    }
}
