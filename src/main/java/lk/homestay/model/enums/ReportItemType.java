package lk.homestay.model.enums;

public enum ReportItemType {
    PROPERTY, USER, REVIEW;

    public String toDb() {
        return name().toLowerCase();
    }

    public static ReportItemType fromDb(String value) {
        if (value == null) return null;
        return ReportItemType.valueOf(value.trim().toUpperCase());
    }
}
