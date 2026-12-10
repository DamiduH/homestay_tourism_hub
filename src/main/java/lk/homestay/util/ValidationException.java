package lk.homestay.util;

/** A business-rule failure with a message safe to show the user. */
public class ValidationException extends Exception {
    public ValidationException(String userMessage) {
        super(userMessage);
    }
}
