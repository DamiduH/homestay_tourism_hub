package lk.homestay.model.enums;

public enum ComplaintStatus {
    OPEN, RESOLVED;

    public String toDb() {
        return name().toLowerCase();
    }

    public static ComplaintStatus fromDb(String value) {
        if (value == null) return null;
        return ComplaintStatus.valueOf(value.trim().toUpperCase());
    }
}
