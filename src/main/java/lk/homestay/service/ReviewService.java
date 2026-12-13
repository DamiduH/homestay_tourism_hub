package lk.homestay.service;

import lk.homestay.dao.BookingDAO;
import lk.homestay.dao.PropertyDAO;
import lk.homestay.dao.ReviewDAO;
import lk.homestay.dao.impl.MySqlReviewDAO;
import lk.homestay.model.Booking;
import lk.homestay.model.Property;
import lk.homestay.model.Review;
import lk.homestay.model.enums.BookingStatus;
import lk.homestay.model.enums.ReviewVisibility;
import lk.homestay.model.enums.Role;
import lk.homestay.util.Session;
import lk.homestay.util.ValidationException;
import lk.homestay.util.Validator;

import java.time.LocalDateTime;
import java.util.List;

public class ReviewService {

    public static final int MAX_TEXT = 1000;

    private final ReviewDAO reviewDAO;
    private final BookingDAO bookingDAO;
    private final PropertyDAO propertyDAO;

    public ReviewService(ReviewDAO reviewDAO, BookingDAO bookingDAO, PropertyDAO propertyDAO) {
        this.reviewDAO = reviewDAO;
        this.bookingDAO = bookingDAO;
        this.propertyDAO = propertyDAO;
    }

    public ReviewService(BookingDAO bookingDAO, PropertyDAO propertyDAO) {
        this(new MySqlReviewDAO(), bookingDAO, propertyDAO);
    }

    public boolean canReview(int bookingId) {
        try {
            Session.requireRole(Role.GUEST);
            if (bookingId <= 0) {
                return false;
            }
            Booking booking = bookingDAO.findById(bookingId);
            if (booking == null) {
                return false;
            }
            if (booking.getGuestId() != Session.currentUserId()) {
                return false;
            }
            if (booking.getBookingStatus() != BookingStatus.COMPLETED) {
                return false;
            }
            return !reviewDAO.existsForBooking(bookingId);
        } catch (Exception e) {
            return false;
        }
    }

    public int leaveReview(int bookingId, int rating, String comment) throws ValidationException {
        Session.requireRole(Role.GUEST);

        if (!Review.isValidRating(rating)) {
            throw new ValidationException("Rating must be between 1 and 5.");
        }
        if (Validator.isBlank(comment)) {
            throw new ValidationException("Please write a comment.");
        }
        String trimmedComment = comment.trim();
        if (Validator.exceedsLength(trimmedComment, MAX_TEXT)) {
            throw new ValidationException("Comment must be " + MAX_TEXT + " characters or fewer.");
        }

        Booking booking = bookingDAO.findById(bookingId);
        if (booking == null) {
            throw new ValidationException("Booking not found.");
        }
        if (booking.getGuestId() != Session.currentUserId()) {
            throw new ValidationException("You can only review your own bookings.");
        }
        if (booking.getBookingStatus() != BookingStatus.COMPLETED) {
            throw new ValidationException("You can only review a stay after it is completed.");
        }
        if (reviewDAO.existsForBooking(bookingId)) {
            throw new ValidationException("You have already reviewed this booking.");
        }

        Review review = new Review();
        review.setGuestId(booking.getGuestId());
        review.setPropertyId(booking.getPropertyId());
        review.setBookingId(bookingId);
        review.setRating(rating);
        review.setComment(trimmedComment);
        review.setReviewDate(LocalDateTime.now());
        review.setVisibilityStatus(ReviewVisibility.VISIBLE);

        return reviewDAO.insert(review);
    }

    public List<Review> getVisibleReviews(int propertyId) {
        return reviewDAO.findVisibleByProperty(propertyId);
    }

    public List<Review> getReviewsForMyProperties() throws ValidationException {
        Session.requireRole(Role.HOST);
        return reviewDAO.findVisibleByHost(Session.currentUserId());
    }

    public void respondToReview(int reviewId, String response) throws ValidationException {
        Session.requireRole(Role.HOST);

        Review review = reviewDAO.findById(reviewId);
        if (review == null) {
            throw new ValidationException("Review not found.");
        }
        if (review.getVisibilityStatus() != ReviewVisibility.VISIBLE) {
            throw new ValidationException("This review has been removed.");
        }

        Property property = propertyDAO != null ? propertyDAO.findById(review.getPropertyId()) : null;
        if (property == null || property.getHostId() != Session.currentUserId()) {
            throw new ValidationException("You can only respond to reviews of your own properties.");
        }

        if (Validator.isBlank(response)) {
            throw new ValidationException("Please write a response.");
        }
        String trimmedResponse = response.trim();
        if (Validator.exceedsLength(trimmedResponse, MAX_TEXT)) {
            throw new ValidationException("Response must be " + MAX_TEXT + " characters or fewer.");
        }

        reviewDAO.saveHostResponse(reviewId, trimmedResponse);
    }
}