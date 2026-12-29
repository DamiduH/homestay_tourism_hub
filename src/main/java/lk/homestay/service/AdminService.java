package lk.homestay.service;

import lk.homestay.dao.BookingDAO;
import lk.homestay.dao.ComplaintDAO;
import lk.homestay.dao.PropertyDAO;
import lk.homestay.dao.ReportDAO;
import lk.homestay.dao.ReviewDAO;
import lk.homestay.dao.UserDAO;
import lk.homestay.dao.impl.MySqlBookingDAO;
import lk.homestay.dao.impl.MySqlComplaintDAO;
import lk.homestay.dao.impl.MySqlPropertyDAO;
import lk.homestay.dao.impl.MySqlReportDAO;
import lk.homestay.dao.impl.MySqlReviewDAO;
import lk.homestay.dao.impl.MySqlUserDAO;
import lk.homestay.model.Complaint;
import lk.homestay.model.Property;
import lk.homestay.model.Report;
import lk.homestay.model.Review;
import lk.homestay.model.User;
import lk.homestay.model.enums.AccountStatus;
import lk.homestay.model.enums.ComplaintStatus;
import lk.homestay.model.enums.PropertyStatus;
import lk.homestay.model.enums.ReportStatus;
import lk.homestay.model.enums.ReviewVisibility;
import lk.homestay.model.enums.Role;
import lk.homestay.util.Session;
import lk.homestay.util.ValidationException;
import lk.homestay.util.Validator;

import java.util.List;

/**
 * Admin rules (US22 to US30). Every method checks the admin role first.
 * Nothing is ever deleted: accounts are deactivated, listings set inactive and reviews hidden.
 */
public class AdminService {

    public static final int MAX_DETAILS = 2000;

    private static final String CHANGED_BY_SOMEONE_ELSE = "This item was changed by someone else. Please refresh.";

    private final UserDAO userDAO;
    private final PropertyDAO propertyDAO;
    private final ReviewDAO reviewDAO;
    private final ComplaintDAO complaintDAO;
    private final ReportDAO reportDAO;
    private final BookingDAO bookingDAO = new MySqlBookingDAO();

    public AdminService() {
        this(new MySqlUserDAO(), new MySqlPropertyDAO(), new MySqlReviewDAO(),
                new MySqlComplaintDAO(), new MySqlReportDAO());
    }

    public AdminService(UserDAO userDAO, PropertyDAO propertyDAO, ReviewDAO reviewDAO,
                        ComplaintDAO complaintDAO, ReportDAO reportDAO) {
        this.userDAO = userDAO;
        this.propertyDAO = propertyDAO;
        this.reviewDAO = reviewDAO;
        this.complaintDAO = complaintDAO;
        this.reportDAO = reportDAO;
    }

    // ---- Users (US22, US23, US30) ----

    public List<User> getAllGuestsAndHosts() throws ValidationException {
        Session.requireRole(Role.ADMIN);
        return userDAO.findAllGuestsAndHosts();
    }

    public void deactivateUser(int userId) throws ValidationException {
        Session.requireRole(Role.ADMIN);
        User user = userDAO.findById(userId);
        if (user == null) {
            throw new ValidationException("User not found.");
        }
        if (user.getRole() == Role.ADMIN) {
            throw new ValidationException("Administrator accounts cannot be deactivated.");
        }
        if (user.getAccountStatus() == AccountStatus.DEACTIVATED) {
            throw new ValidationException("This account is already deactivated.");
        }
        requireChanged(userDAO.updateStatus(userId, AccountStatus.DEACTIVATED));
    }

    public void reactivateUser(int userId) throws ValidationException {
        Session.requireRole(Role.ADMIN);
        User user = userDAO.findById(userId);
        if (user == null) {
            throw new ValidationException("User not found.");
        }
        if (user.getAccountStatus() != AccountStatus.DEACTIVATED) {
            throw new ValidationException("Only deactivated accounts can be reactivated.");
        }
        requireChanged(userDAO.updateStatus(userId, AccountStatus.ACTIVE));
    }

    // ---- Listings (US24, US28) ----

    public List<Property> getActiveListings() throws ValidationException {
        Session.requireRole(Role.ADMIN);
        return propertyDAO.findAllActiveWithHost();
    }

    public Property getListingDetails(int propertyId) throws ValidationException {
        Session.requireRole(Role.ADMIN);
        Property property = propertyDAO.findById(propertyId);
        if (property == null) {
            throw new ValidationException("Property not found.");
        }
        return property;
    }

    /** Number of confirmed bookings on a listing, shown in the remove confirmation. */
    public int countConfirmedBookings(int propertyId) throws ValidationException {
        Session.requireRole(Role.ADMIN);
        return bookingDAO.findConfirmedByProperty(propertyId).size();
    }

    /** The schema has no "removed" status, so a removed listing becomes inactive. */
    public void removeListing(int propertyId) throws ValidationException {
        Property property = getListingDetails(propertyId);
        if (property.getActiveStatus() == PropertyStatus.INACTIVE) {
            throw new ValidationException("This listing is already removed or inactive.");
        }
        requireChanged(propertyDAO.updateStatus(propertyId, PropertyStatus.INACTIVE));
    }

    // ---- Reviews (US27) ----

    public List<Review> getAllReviews() throws ValidationException {
        Session.requireRole(Role.ADMIN);
        return reviewDAO.findAll();
    }

    public void removeReview(int reviewId) throws ValidationException {
        Session.requireRole(Role.ADMIN);
        Review review = reviewDAO.findById(reviewId);
        if (review == null) {
            throw new ValidationException("Review not found.");
        }
        if (review.getVisibilityStatus() == ReviewVisibility.HIDDEN) {
            throw new ValidationException("This review has already been removed.");
        }
        requireChanged(reviewDAO.hide(reviewId));
    }

    // ---- Complaints (US25, US29) ----

    /** A null filter returns every complaint. */
    public List<Complaint> getComplaints(ComplaintStatus filter) throws ValidationException {
        Session.requireRole(Role.ADMIN);
        return complaintDAO.findByStatus(filter);
    }

    public void resolveComplaint(int complaintId, String details) throws ValidationException {
        Session.requireRole(Role.ADMIN);
        Complaint complaint = complaintDAO.findById(complaintId);
        if (complaint == null) {
            throw new ValidationException("Complaint not found.");
        }
        if (complaint.getComplaintStatus() == ComplaintStatus.RESOLVED) {
            throw new ValidationException("Only open complaints can be resolved.");
        }
        if (Validator.isBlank(details)) {
            throw new ValidationException("Please enter the resolution details.");
        }
        String trimmedDetails = details.trim();
        if (Validator.exceedsLength(trimmedDetails, MAX_DETAILS)) {
            throw new ValidationException("Resolution details must be " + MAX_DETAILS + " characters or fewer.");
        }
        requireChanged(complaintDAO.resolve(complaintId, trimmedDetails));
    }

    // ---- Reports (US26) ----

    /** A null filter returns every report. */
    public List<Report> getReports(ReportStatus filter) throws ValidationException {
        Session.requireRole(Role.ADMIN);
        return reportDAO.findByStatus(filter);
    }

    public void markReportReviewed(int reportId) throws ValidationException {
        Session.requireRole(Role.ADMIN);
        Report report = reportDAO.findById(reportId);
        if (report == null) {
            throw new ValidationException("Report not found.");
        }
        if (report.getReportStatus() == ReportStatus.REVIEWED) {
            throw new ValidationException("This report has already been reviewed.");
        }
        requireChanged(reportDAO.markReviewed(reportId));
    }

    /** One line about the reported item. The item id is not a foreign key, so the item may be missing. */
    public String describeReportedItem(Report report) throws ValidationException {
        Session.requireRole(Role.ADMIN);
        if (report == null) {
            throw new ValidationException("Report not found.");
        }
        int itemId = report.getReportedItemId();
        return switch (report.getReportedItemType()) {
            case PROPERTY -> describeProperty(itemId);
            case USER -> describeUser(itemId);
            case REVIEW -> describeReview(itemId);
        };
    }

    private String describeProperty(int propertyId) {
        Property property = propertyDAO.findById(propertyId);
        if (property == null) {
            return "Property #" + propertyId + " no longer exists.";
        }
        return "Property #" + propertyId + ": " + property.getPropertyName()
                + " (host " + property.getHostName() + ", " + property.getActiveStatus().toDb() + ")";
    }

    private String describeUser(int userId) {
        User user = userDAO.findById(userId);
        if (user == null) {
            return "User #" + userId + " no longer exists.";
        }
        return "User #" + userId + ": " + user.getName()
                + " (" + user.getRole().toDb() + ", " + user.getAccountStatus().toDb() + ")";
    }

    private String describeReview(int reviewId) {
        Review review = reviewDAO.findById(reviewId);
        if (review == null) {
            return "Review #" + reviewId + " no longer exists.";
        }
        String comment = review.getComment() == null ? "" : review.getComment().replaceAll("\\s+", " ").trim();
        return "Review #" + reviewId + " by " + review.getGuestName() + ", " + review.getRating() + "/"
                + Review.MAX_RATING + ": \"" + comment + "\" (" + review.getVisibilityStatus().toDb() + ")";
    }

    /** A DAO update returns false when no row was changed. */
    private static void requireChanged(boolean changed) throws ValidationException {
        if (!changed) {
            throw new ValidationException(CHANGED_BY_SOMEONE_ELSE);
        }
    }
}
