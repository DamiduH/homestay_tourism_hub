package lk.homestay.model.enums;

public enum AccountStatus {
    ACTIVE, DEACTIVATED;

    public String toDb() {
        return name().toLowerCase();
    }

    public static AccountStatus fromDb(String value) {
        if (value == null) return null;
        return AccountStatus.valueOf(value.trim().toUpperCase());
    }
}
