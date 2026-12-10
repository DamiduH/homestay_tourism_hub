package lk.homestay.util;

import java.sql.SQLException;

public class DataAccessException extends RuntimeException {
    private static final String GENERIC = "A database error occurred. Please try again.";

    public DataAccessException(String message, SQLException cause) {
        super(message, cause);
    }

    /** True when a trigger raised SQLSTATE 45000. */
    public boolean isRuleViolation() {
        return getCause() instanceof SQLException && "45000".equals(((SQLException) getCause()).getSQLState());
    }

    public String getUserMessage() {
        return isRuleViolation() ? getCause().getMessage() : GENERIC;
    }
}
