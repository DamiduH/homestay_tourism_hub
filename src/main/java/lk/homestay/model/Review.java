package lk.homestay.model;

import lk.homestay.model.enums.*;
import java.time.*;

public class Review {
    private int reviewId;
    private int guestId;
    private int propertyId;
    private int bookingId;
    private int rating;
    private String comment;
    private String hostResponse;
    private LocalDateTime reviewDate;
    private ReviewVisibility visibilityStatus;
    private String guestName;
    private String propertyName;

    public int getReviewId() { return reviewId; }
    public void setReviewId(int reviewId) { this.reviewId = reviewId; }
    public int getGuestId() { return guestId; }
    public void setGuestId(int guestId) { this.guestId = guestId; }
    public int getPropertyId() { return propertyId; }
    public void setPropertyId(int propertyId) { this.propertyId = propertyId; }
    public int getBookingId() { return bookingId; }
    public void setBookingId(int bookingId) { this.bookingId = bookingId; }
    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public String getHostResponse() { return hostResponse; }
    public void setHostResponse(String hostResponse) { this.hostResponse = hostResponse; }
    public LocalDateTime getReviewDate() { return reviewDate; }
    public void setReviewDate(LocalDateTime reviewDate) { this.reviewDate = reviewDate; }
    public ReviewVisibility getVisibilityStatus() { return visibilityStatus; }
    public void setVisibilityStatus(ReviewVisibility visibilityStatus) { this.visibilityStatus = visibilityStatus; }
    public String getGuestName() { return guestName; }
    public void setGuestName(String guestName) { this.guestName = guestName; }
    public String getPropertyName() { return propertyName; }
    public void setPropertyName(String propertyName) { this.propertyName = propertyName; }

    public static final int MIN_RATING = 1, MAX_RATING = 5;

    public static boolean isValidRating(int rating) {
        return rating >= MIN_RATING && rating <= MAX_RATING;
    }
}
