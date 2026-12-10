package lk.homestay.util;

import java.util.regex.Pattern;

public class Validator {
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^07\\d{8}$");
    private static final Pattern NIC = Pattern.compile("^(\\d{9}[VvXx]|\\d{12})$");

    public static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
    public static boolean isValidEmail(String s) { return s != null && EMAIL.matcher(s.trim()).matches(); }
    public static boolean isValidPhone(String s) { return s != null && PHONE.matcher(s.trim()).matches(); }
    public static boolean isValidNic(String s) { return s != null && NIC.matcher(s.trim()).matches(); }
    public static boolean exceedsLength(String s, int max) { return s != null && s.length() > max; }
}
