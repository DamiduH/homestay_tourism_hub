package lk.homestay.model;

import java.time.*;
import java.math.BigDecimal;

public class Invoice {
    private int invoiceId;
    private int bookingId;
    private LocalDateTime issueDate;
    private int numberOfNights;
    private BigDecimal pricePerNight;
    private BigDecimal totalAmount;

    public int getInvoiceId() { return invoiceId; }
    public void setInvoiceId(int invoiceId) { this.invoiceId = invoiceId; }
    public int getBookingId() { return bookingId; }
    public void setBookingId(int bookingId) { this.bookingId = bookingId; }
    public LocalDateTime getIssueDate() { return issueDate; }
    public void setIssueDate(LocalDateTime issueDate) { this.issueDate = issueDate; }
    public int getNumberOfNights() { return numberOfNights; }
    public void setNumberOfNights(int numberOfNights) { this.numberOfNights = numberOfNights; }
    public BigDecimal getPricePerNight() { return pricePerNight; }
    public void setPricePerNight(BigDecimal pricePerNight) { this.pricePerNight = pricePerNight; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    /** Builds an invoice for a booking; sets nights and total. */
    public static Invoice generateFor(Booking booking, BigDecimal pricePerNight) {
        Invoice inv = new Invoice();
        inv.setBookingId(booking.getBookingId());
        inv.setIssueDate(LocalDateTime.now());
        inv.setPricePerNight(pricePerNight);
        inv.setNumberOfNights(inv.calculateNumberOfNights(booking.getCheckInDate(), booking.getCheckOutDate()));
        inv.setTotalAmount(inv.calculateTotalAmount());
        return inv;
    }

    public int calculateNumberOfNights(LocalDate checkIn, LocalDate checkOut) {
        return (int) java.time.temporal.ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    /** nights x pricePerNight */
    public BigDecimal calculateTotalAmount() {
        if (pricePerNight == null) return BigDecimal.ZERO;
        return pricePerNight.multiply(BigDecimal.valueOf(numberOfNights));
    }
}
