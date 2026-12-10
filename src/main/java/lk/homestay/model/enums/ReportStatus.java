package lk.homestay.model.enums;

public enum ReportStatus {
    PENDING, REVIEWED;

    public String toDb() {
        return name().toLowerCase();
    }

    public static ReportStatus fromDb(String value) {
        if (value == null) return null;
        return ReportStatus.valueOf(value.trim().toUpperCase());
    }
}
