package lk.homestay.service;

import lk.homestay.dao.BookingDAO;
import lk.homestay.dao.PropertyDAO;
import lk.homestay.dao.UserDAO;
import lk.homestay.dao.impl.MySqlPropertyDAO;
import lk.homestay.dao.impl.MySqlUserDAO;
import lk.homestay.model.Booking;
import lk.homestay.model.Facility;
import lk.homestay.model.Property;
import lk.homestay.model.PropertyPhoto;
import lk.homestay.model.User;
import lk.homestay.model.enums.AccountStatus;
import lk.homestay.model.UnavailablePeriod;
import lk.homestay.model.enums.PropertyStatus;
import lk.homestay.model.enums.Role;
import lk.homestay.util.Session;
import lk.homestay.util.ValidationException;
import lk.homestay.util.Validator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PropertyService {
    public static final BigDecimal MAX_PRICE = new BigDecimal("99999999.99");

    private final PropertyDAO propertyDAO;
    private final BookingDAO bookingDAO;
    private final UserDAO userDAO;

    /**
     * Default wiring for the app. BookingDAO is null until Member 1's MySqlBookingDAO is merged;
     * then pass new MySqlBookingDAO() here so the two booking rules below are enforced
     * (max guests vs confirmed bookings, and blocking dates that overlap a booking).
     * The database trigger trg_unavailable_before_insert still refuses overlapping blocks meanwhile.
     */
    public PropertyService() {
        this(new MySqlPropertyDAO(), null, new MySqlUserDAO());
    }

    public PropertyService(PropertyDAO propertyDAO, BookingDAO bookingDAO, UserDAO userDAO) {
        this.propertyDAO = propertyDAO != null ? propertyDAO : new MySqlPropertyDAO();
        this.bookingDAO = bookingDAO;
        this.userDAO = userDAO != null ? userDAO : new MySqlUserDAO();
    }

    public int addProperty(Property p, List<Integer> facilityIds, List<String> photoUrls)
            throws ValidationException {
        Session.requireRole(Role.HOST);

        if (p == null) {
            throw new ValidationException("Property name and location are required.");
        }

        validateRequiredAndLengths(
                p.getPropertyName(),
                p.getLocation(),
                p.getContactInformation()
        );
        validatePrice(p.getPricePerNight());
        validateMinimumGuests(p.getMaximumGuests());
        validatePhotoUrls(photoUrls);

        p.setHostId(Session.currentUserId());
        p.setActiveStatus(PropertyStatus.ACTIVE);

        int newPropertyId = propertyDAO.insert(p);
        p.setPropertyId(newPropertyId);

        List<Integer> safeFacilityIds = facilityIds != null ? facilityIds : Collections.emptyList();
        propertyDAO.setFacilities(newPropertyId, safeFacilityIds);

        if (photoUrls != null) {
            for (int i = 0; i < photoUrls.size(); i++) {
                String url = photoUrls.get(i);
                boolean isCover = (i == 0);
                propertyDAO.addPhoto(newPropertyId, url, isCover);
            }
        }

        return newPropertyId;
    }

    public void updateProperty(Property p, List<Integer> facilityIds) throws ValidationException {
        Session.requireRole(Role.HOST);

        if (p == null) {
            throw new ValidationException("Property not found.");
        }

        Property existing = requireOwnProperty(p.getPropertyId());

        validateRequiredAndLengths(
                p.getPropertyName(),
                p.getLocation(),
                p.getContactInformation()
        );
        validateMinimumGuests(p.getMaximumGuests());

        if (bookingDAO != null) {
            List<Booking> confirmedBookings = bookingDAO.findConfirmedByProperty(existing.getPropertyId());
            if (confirmedBookings != null && !confirmedBookings.isEmpty()) {
                int maxBookedGuests = 0;
                for (Booking booking : confirmedBookings) {
                    if (booking != null && booking.getNumberOfGuests() > maxBookedGuests) {
                        maxBookedGuests = booking.getNumberOfGuests();
                    }
                }
                if (p.getMaximumGuests() < maxBookedGuests) {
                    throw new ValidationException(
                            "Maximum guests cannot be lower than an existing confirmed booking ("
                                    + maxBookedGuests + " guests)."
                    );
                }
            }
        }

        // Preserve existing host, status, and price during property update (price changes via setPrice).
        p.setHostId(existing.getHostId());
        p.setActiveStatus(existing.getActiveStatus());
        p.setPricePerNight(existing.getPricePerNight());

        propertyDAO.update(p);

        List<Integer> safeFacilityIds = facilityIds != null ? facilityIds : Collections.emptyList();
        propertyDAO.setFacilities(existing.getPropertyId(), safeFacilityIds);
    }

    public int addPhoto(int propertyId, String photoUrl, boolean cover) throws ValidationException {
        Session.requireRole(Role.HOST);
        Property existing = requireOwnProperty(propertyId);
        validateSinglePhotoUrl(photoUrl);
        return propertyDAO.addPhoto(existing.getPropertyId(), photoUrl, cover);
    }

    public void removePhoto(int propertyId, int photoId) throws ValidationException {
        Session.requireRole(Role.HOST);
        Property existing = requireOwnProperty(propertyId);
        boolean belongsToProperty = false;
        if (existing.getPhotos() != null) {
            for (PropertyPhoto photo : existing.getPhotos()) {
                if (photo != null && photo.getPhotoId() == photoId) {
                    belongsToProperty = true;
                    break;
                }
            }
        }
        if (!belongsToProperty) {
            throw new ValidationException("Photo not found.");
        }
        propertyDAO.deletePhoto(photoId);
    }

    public void setPrice(int propertyId, BigDecimal price) throws ValidationException {
        Session.requireRole(Role.HOST);
        Property existing = requireOwnProperty(propertyId);
        validatePrice(price);
        propertyDAO.updatePrice(existing.getPropertyId(), price);
    }

    public int blockDates(int propertyId, LocalDate start, LocalDate end, String reason)
            throws ValidationException {
        Session.requireRole(Role.HOST);
        Property existing = requireOwnProperty(propertyId);

        if (start == null || end == null) {
            throw new ValidationException("Please enter both dates.");
        }
        if (!end.isAfter(start)) {
            throw new ValidationException("End date must be after start date.");
        }
        if (start.isBefore(LocalDate.now())) {
            throw new ValidationException("Blocked dates cannot start in the past.");
        }
        if (Validator.exceedsLength(reason, 255)) {
            throw new ValidationException("Reason must be 255 characters or fewer.");
        }
        if (bookingDAO != null && bookingDAO.hasOverlap(existing.getPropertyId(), start, end)) {
            throw new ValidationException("These dates overlap a confirmed booking.");
        }

        List<UnavailablePeriod> existingPeriods = propertyDAO.findUnavailablePeriods(existing.getPropertyId());
        if (existingPeriods != null) {
            for (UnavailablePeriod period : existingPeriods) {
                if (period != null
                        && start.equals(period.getStartDate())
                        && end.equals(period.getEndDate())) {
                    throw new ValidationException("These dates are already blocked.");
                }
            }
        }

        UnavailablePeriod period = new UnavailablePeriod();
        period.setPropertyId(existing.getPropertyId());
        period.setStartDate(start);
        period.setEndDate(end);
        period.setReason(reason);

        return propertyDAO.addUnavailablePeriod(period);
    }

    public void unblockDates(int unavailableId) throws ValidationException {
        Session.requireRole(Role.HOST);

        UnavailablePeriod period = propertyDAO.findUnavailablePeriodById(unavailableId);
        if (period == null) {
            throw new ValidationException("Blocked period not found.");
        }

        requireOwnProperty(period.getPropertyId());
        propertyDAO.deleteUnavailablePeriod(unavailableId);
    }

    public void deactivateProperty(int propertyId) throws ValidationException {
        Session.requireRole(Role.HOST);
        Property existing = requireOwnProperty(propertyId);
        if (existing.getActiveStatus() == PropertyStatus.INACTIVE) {
            throw new ValidationException("This property is already inactive.");
        }
        propertyDAO.updateStatus(existing.getPropertyId(), PropertyStatus.INACTIVE);
    }

    public List<Property> searchByLocation(String text) throws ValidationException {
        Session.requireRole(Role.GUEST);
        if (Validator.isBlank(text)) {
            throw new ValidationException("Please enter a location to search.");
        }
        List<Property> results = propertyDAO.searchActiveByLocation(text.trim());
        return results != null ? results : new ArrayList<>();
    }

    public Property getPropertyDetails(int id) throws ValidationException {
        Property property = propertyDAO.findById(id);
        if (property == null) {
            throw new ValidationException("This property is not available.");
        }
        // The owning host may still open their own listing (edit and availability dialogs).
        boolean isOwner = Session.getCurrentUser() != null && Session.currentUserId() == property.getHostId();
        if (isOwner) {
            return property;
        }
        if (property.getActiveStatus() != PropertyStatus.ACTIVE) {
            throw new ValidationException("This property is not available.");
        }
        User host = userDAO.findById(property.getHostId());
        if (host == null || host.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ValidationException("This property is not available.");
        }
        return property;
    }

    public List<UnavailablePeriod> getBlockedPeriods(int propertyId) {
        List<UnavailablePeriod> periods = propertyDAO.findUnavailablePeriods(propertyId);
        return periods != null ? periods : new ArrayList<>();
    }

    public List<Facility> getAllFacilities() {
        List<Facility> facilities = propertyDAO.findAllFacilities();
        return facilities != null ? facilities : new ArrayList<>();
    }

    public List<Property> getMyProperties() throws ValidationException {
        Session.requireRole(Role.HOST);
        List<Property> properties = propertyDAO.findByHost(Session.currentUserId());
        return properties != null ? properties : new ArrayList<>();
    }

    private Property requireOwnProperty(int propertyId) throws ValidationException {
        Property property = propertyDAO.findById(propertyId);
        if (property == null) {
            throw new ValidationException("Property not found.");
        }
        if (property.getHostId() != Session.currentUserId()) {
            throw new ValidationException("You can only manage your own properties.");
        }
        return property;
    }

    private void validateRequiredAndLengths(String propertyName, String location, String contactInformation)
            throws ValidationException {
        if (Validator.isBlank(propertyName) || Validator.isBlank(location)) {
            throw new ValidationException("Property name and location are required.");
        }
        if (Validator.isBlank(contactInformation)) {
            throw new ValidationException("Contact information is required.");
        }
        if (Validator.exceedsLength(propertyName, 150)) {
            throw new ValidationException("Property name must be 150 characters or fewer.");
        }
        if (Validator.exceedsLength(location, 255)) {
            throw new ValidationException("Location must be 255 characters or fewer.");
        }
        if (Validator.exceedsLength(contactInformation, 100)) {
            throw new ValidationException("Contact information must be 100 characters or fewer.");
        }
    }

    private void validatePrice(BigDecimal price) throws ValidationException {
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Price must be greater than zero.");
        }
        if (price.compareTo(MAX_PRICE) > 0) {
            throw new ValidationException("Price is too large.");
        }
    }

    private void validateMinimumGuests(int maximumGuests) throws ValidationException {
        if (maximumGuests < 1) {
            throw new ValidationException("Maximum guests must be at least 1.");
        }
    }

    private void validatePhotoUrls(List<String> photoUrls) throws ValidationException {
        if (photoUrls == null) {
            return;
        }
        for (String url : photoUrls) {
            validateSinglePhotoUrl(url);
        }
    }

    private void validateSinglePhotoUrl(String photoUrl) throws ValidationException {
        if (Validator.exceedsLength(photoUrl, 255)) {
            throw new ValidationException("Photo path must be 255 characters or fewer.");
        }
    }
}