package lk.homestay.ui;

import lk.homestay.util.DataAccessException;
import lk.homestay.util.ValidationException;

import javax.swing.JOptionPane;
import java.awt.Component;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class UiUtil {
    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(Component parent, String question) {
        return JOptionPane.showConfirmDialog(parent, question, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    /** yyyy-MM-dd */
    public static LocalDate parseDate(String text) throws ValidationException {
        if (text == null || text.trim().isEmpty()) return null;
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new ValidationException("Please enter dates as yyyy-MM-dd.");
        }
    }

    public static void handle(Component parent, Exception e) {
        if (e instanceof ValidationException) showError(parent, e.getMessage());
        else if (e instanceof DataAccessException) showError(parent, ((DataAccessException) e).getUserMessage());
        else showError(parent, "Something went wrong. Please try again.");
    }
}
