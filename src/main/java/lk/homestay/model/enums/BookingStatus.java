package lk.homestay.model.enums;

public enum BookingStatus {
    CONFIRMED, CANCELLED, COMPLETED;

    public String toDb() {
        return name().toLowerCase();
    }

    public static BookingStatus fromDb(String value) {
        if (value == null) return null;
        return BookingStatus.valueOf(value.trim().toUpperCase());
    }
}
