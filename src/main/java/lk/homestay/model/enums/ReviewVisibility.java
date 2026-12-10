package lk.homestay.model.enums;

public enum ReviewVisibility {
    VISIBLE, HIDDEN;

    public String toDb() {
        return name().toLowerCase();
    }

    public static ReviewVisibility fromDb(String value) {
        if (value == null) return null;
        return ReviewVisibility.valueOf(value.trim().toUpperCase());
    }
}
