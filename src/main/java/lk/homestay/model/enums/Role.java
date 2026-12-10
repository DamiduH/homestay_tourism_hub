package lk.homestay.model.enums;

public enum Role {
    GUEST, HOST, ADMIN;

    public String toDb() {
        return name().toLowerCase();
    }

    public static Role fromDb(String value) {
        if (value == null) return null;
        return Role.valueOf(value.trim().toUpperCase());
    }
}
