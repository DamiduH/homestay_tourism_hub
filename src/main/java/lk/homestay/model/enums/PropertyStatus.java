package lk.homestay.model.enums;

public enum PropertyStatus {
    ACTIVE, INACTIVE;

    public String toDb() {
        return name().toLowerCase();
    }

    public static PropertyStatus fromDb(String value) {
        if (value == null) return null;
        return PropertyStatus.valueOf(value.trim().toUpperCase());
    }
}
