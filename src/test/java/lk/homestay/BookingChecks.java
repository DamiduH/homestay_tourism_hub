package lk.homestay;

import lk.homestay.dao.BookingDAO;
import lk.homestay.dao.InvoiceDAO;
import lk.homestay.dao.impl.MySqlBookingDAO;
import lk.homestay.dao.impl.MySqlInvoiceDAO;
import lk.homestay.db.DBConnection;
import lk.homestay.model.Booking;
import lk.homestay.model.Invoice;
import lk.homestay.model.enums.BookingStatus;
import lk.homestay.service.AuthService;
import lk.homestay.service.BookingService;
import lk.homestay.util.PasswordUtil;
import lk.homestay.util.ValidationException;
import lk.homestay.util.Validator;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Member 1 console checks (spec 01, section 13). Reset the database first:
 * 01_schema.sql, 02_fixes.sql, 03_test_data.sql. Checks run in order and share state,
 * so the read-only checks run before the ones that add or cancel bookings.
 *
 * The SQL trigger checks (TC08 to TC11) run inside a transaction that is rolled back,
 * so they leave the test data unchanged. TC06 only checks the usage line; opening a
 * test frame is checked by hand.
 */
public class BookingChecks {
    private static final String PASSWORD = "Test@123";
    private static final LocalDate JUN_1 = LocalDate.of(2027, 6, 1);
    private static final LocalDate JUN_4 = LocalDate.of(2027, 6, 4);

    private static final BookingService service = new BookingService();
    private static final BookingDAO bookingDAO = new MySqlBookingDAO();
    private static final InvoiceDAO invoiceDAO = new MySqlInvoiceDAO();
    private static final AuthService auth = new AuthService();

    private static int passed;
    private static int failed;
    private static int tc16BookingId;

    public static void main(String[] args) {
        run("M1-TC01", BookingChecks::tc01);
        run("M1-TC02", BookingChecks::tc02);
        run("M1-TC03", BookingChecks::tc03);
        run("M1-TC04", BookingChecks::tc04);
        run("M1-TC05", BookingChecks::tc05);
        run("M1-TC06", BookingChecks::tc06);
        run("M1-TC07", BookingChecks::tc07);
        run("M1-TC08", BookingChecks::tc08);
        run("M1-TC09", BookingChecks::tc09);
        run("M1-TC10", BookingChecks::tc10);
        run("M1-TC11", BookingChecks::tc11);
        run("M1-TC12", BookingChecks::tc12);
        run("M1-TC13", BookingChecks::tc13);
        run("M1-TC14", BookingChecks::tc14);
        run("M1-TC15", BookingChecks::tc15);
        // Read checks before anything adds or cancels bookings.
        run("M1-TC34", BookingChecks::tc34);
        run("M1-TC30", BookingChecks::tc30);
        run("M1-TC31", BookingChecks::tc31);
        run("M1-TC32", BookingChecks::tc32);
        run("M1-TC33", BookingChecks::tc33);
        // Create, then cancel.
        run("M1-TC16", BookingChecks::tc16);
        run("M1-TC17", BookingChecks::tc17);
        run("M1-TC18", BookingChecks::tc18);
        run("M1-TC19", BookingChecks::tc19);
        run("M1-TC20", BookingChecks::tc20);
        run("M1-TC21", BookingChecks::tc21);
        run("M1-TC22", BookingChecks::tc22);
        run("M1-TC23", BookingChecks::tc23);
        run("M1-TC24", BookingChecks::tc24);
        run("M1-TC25", BookingChecks::tc25);
        run("M1-TC26", BookingChecks::tc26);
        run("M1-TC27", BookingChecks::tc27);
        run("M1-TC28", BookingChecks::tc28);
        run("M1-TC29", BookingChecks::tc29);

        System.out.printf("%nSummary: %d passed, %d failed%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ---- Phase 0: models, utilities, DevLauncher, SQL ----

    private static void tc01() {
        Booking b = new Booking();
        b.setCheckInDate(JUN_1);
        b.setCheckOutDate(JUN_4);
        Invoice inv = Invoice.generateFor(b, new BigDecimal("8500"));
        check(inv.getNumberOfNights() == 3, "expected 3 nights, got " + inv.getNumberOfNights());
        checkMoney(inv.getTotalAmount(), "25500.00");
    }

    private static void tc02() {
        Booking b = bookingDAO.findById(5);
        check(b != null, "booking 5 should exist");
        check(b.getNumberOfNights() == 3, "expected 3 nights, got " + b.getNumberOfNights());
    }

    private static void tc03() {
        check(Validator.isValidNic("199012345678"), "199012345678 should be valid");
        check(Validator.isValidNic("901234567V"), "901234567V should be valid");
        check(!Validator.isValidNic("12345"), "12345 should be invalid");
    }

    private static void tc04() {
        check(Validator.isValidPhone("0771234567"), "0771234567 should be valid");
        check(!Validator.isValidPhone("0112345"), "0112345 should be invalid");
    }

    private static void tc05() throws Exception {
        String db = scalarString("SELECT SHA2('Test@123', 256)");
        check(PasswordUtil.hash("Test@123").equals(db), "Java and MySQL hashes differ");
    }

    // DevLauncher with no arguments prints the usage line. (The test frame part is checked by hand.)
    private static void tc06() throws Exception {
        String java = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
        Process p = new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"), "lk.homestay.DevLauncher")
                .redirectErrorStream(true).start();
        StringBuilder out = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String line;
            while ((line = r.readLine()) != null) out.append(line).append('\n');
        }
        p.waitFor();
        check(out.toString().contains(DevLauncher.USAGE), "usage line not printed, got: " + out);
    }

    private static void tc07() throws Exception {
        check(scalarInt("SELECT COUNT(*) FROM bookings") == 6, "expected 6 bookings");
        check(scalarInt("SELECT COUNT(*) FROM properties") == 6, "expected 6 properties");
    }

    // Booking for deactivated user 3 -> F1 trigger error
    private static void tc08() throws Exception {
        inRolledBackTransaction(con -> expectTriggerError(con,
                "INSERT INTO bookings (guest_id, property_id, check_in_date, check_out_date, number_of_guests, booking_status) "
                + "VALUES (3, 1, '2027-08-01', '2027-08-03', 1, 'confirmed')"));
    }

    // Booking for property 5 (inactive), then property 6 (deactivated host) -> F1 trigger error both times
    private static void tc09() throws Exception {
        inRolledBackTransaction(con -> {
            expectTriggerError(con,
                    "INSERT INTO bookings (guest_id, property_id, check_in_date, check_out_date, number_of_guests, booking_status) "
                    + "VALUES (1, 5, '2027-08-01', '2027-08-03', 1, 'confirmed')");
            expectTriggerError(con,
                    "INSERT INTO bookings (guest_id, property_id, check_in_date, check_out_date, number_of_guests, booking_status) "
                    + "VALUES (1, 6, '2027-08-01', '2027-08-03', 1, 'confirmed')");
        });
    }

    // Valid booking, then its invoice with total_amount = 1 -> F3 trigger error
    private static void tc10() throws Exception {
        inRolledBackTransaction(con -> {
            int id;
            try (Statement st = con.createStatement()) {
                st.executeUpdate("INSERT INTO bookings (guest_id, property_id, check_in_date, check_out_date, number_of_guests, booking_status) "
                        + "VALUES (2, 4, '2027-08-01', '2027-08-03', 1, 'confirmed')", Statement.RETURN_GENERATED_KEYS);
                try (ResultSet k = st.getGeneratedKeys()) {
                    k.next();
                    id = k.getInt(1);
                }
            }
            expectTriggerError(con, "INSERT INTO invoices (booking_id, number_of_nights, price_per_night, total_amount) "
                    + "VALUES (" + id + ", 2, 6800.00, 1)");
        });
    }

    // Cancel booking 5 with cancelled_by = 5 -> F4 trigger error; v_active_properties hides property 6
    private static void tc11() throws Exception {
        inRolledBackTransaction(con -> expectTriggerError(con,
                "UPDATE bookings SET booking_status = 'cancelled', cancelled_at = NOW(), cancelled_by = 5, "
                + "cancellation_reason = 'x' WHERE booking_id = 5"));
        check(scalarInt("SELECT COUNT(*) FROM v_active_properties WHERE property_id = 6") == 0,
                "property 6 should not be in v_active_properties");
    }

    // ---- DAO checks ----

    private static void tc12() {
        check(bookingDAO.hasOverlap(1, LocalDate.of(2027, 3, 11), LocalDate.of(2027, 3, 12)), "2027-03-11..12 should overlap");
        check(!bookingDAO.hasOverlap(1, LocalDate.of(2027, 3, 13), LocalDate.of(2027, 3, 15)), "touching dates should not overlap");
    }

    private static void tc13() {
        check(bookingDAO.isBlocked(1, LocalDate.of(2027, 4, 2), LocalDate.of(2027, 4, 3)), "2027-04-02..03 should be blocked");
        Booking b5 = bookingDAO.findByHost(4, BookingStatus.CONFIRMED).stream()
                .filter(b -> b.getBookingId() == 5).findFirst().orElse(null);
        check(b5 != null, "findByHost(4, CONFIRMED) should contain booking 5");
        check("Nimal Perera".equals(b5.getGuestName()), "guest should be Nimal Perera, got " + b5.getGuestName());
    }

    private static void tc14() {
        Booking before = bookingDAO.findById(4);
        check(!bookingDAO.cancel(4, 1, "again"), "cancel on a cancelled booking should return false");
        Booking after = bookingDAO.findById(4);
        check(after.getBookingStatus() == BookingStatus.CANCELLED, "booking 4 should stay cancelled");
        check(before.getCancellationReason().equals(after.getCancellationReason()), "reason should be unchanged");
        check(before.getCancelledAt().equals(after.getCancelledAt()), "cancelled_at should be unchanged");
    }

    private static void tc15() {
        Invoice inv = invoiceDAO.findByBookingId(5);
        check(inv != null, "invoice for booking 5 should exist");
        check(inv.getNumberOfNights() == 3, "expected 3 nights");
        checkMoney(inv.getPricePerNight(), "8500.00");
        checkMoney(inv.getTotalAmount(), "25500.00");
    }

    // ---- Service: read methods ----

    // Booking 3 (past check-out) is completed by completePastBookings(), which Main calls at start.
    private static void tc34() {
        Booking before = bookingDAO.findById(3);
        check(before.getBookingStatus() == BookingStatus.CONFIRMED,
                "booking 3 should start confirmed, got " + before.getBookingStatus()
                + " (the daily database event may already have run)");
        int changed = service.completePastBookings();
        check(changed >= 1, "at least one booking should be completed");
        check(bookingDAO.findById(3).getBookingStatus() == BookingStatus.COMPLETED, "booking 3 should be completed");
    }

    private static void tc30() throws Exception {
        login("nimal.perera@gmail.com");
        List<Integer> ids = bookingIds(service.getMyBookingHistory());
        check(ids.equals(List.of(1, 4, 5)), "expected [1, 4, 5], got " + ids);
    }

    private static void tc31() throws Exception {
        login("saman.perera@gmail.com");
        List<Booking> list = service.getHostUpcomingBookings();
        check(bookingIds(list).equals(List.of(5)), "expected [5], got " + bookingIds(list));
        Booking b = list.get(0);
        check("Nimal Perera".equals(b.getGuestName()), "guest name");
        check("0771234567".equals(b.getGuestPhone()), "guest phone");
        check(LocalDate.of(2027, 3, 10).equals(b.getCheckInDate()) && LocalDate.of(2027, 3, 13).equals(b.getCheckOutDate()), "dates");
        check(b.getNumberOfGuests() == 2, "2 guests");
    }

    private static void tc32() throws Exception {
        login("saman.perera@gmail.com");
        List<Integer> saman = bookingIds(service.getHostCompletedBookings());
        check(saman.equals(List.of(1, 2)), "user 4 expected [1, 2], got " + saman);
        login("iresha.silva@gmail.com");
        List<Integer> iresha = bookingIds(service.getHostCompletedBookings());
        check(iresha.equals(List.of(3, 6)), "user 5 expected [3, 6], got " + iresha);
    }

    private static void tc33() throws Exception {
        login("kamal.silva@gmail.com");
        expectMessage(() -> service.getInvoice(5), "You do not have access to this booking.");
        login("nimal.perera@gmail.com");
        checkMoney(service.getInvoice(5).getTotalAmount(), "25500.00");
    }

    // ---- Service: create ----

    private static void tc16() throws Exception {
        login("nimal.perera@gmail.com");
        Booking b = service.createBooking(1, JUN_1, JUN_4, 2);
        check(b.getBookingId() > 0, "new booking id expected");
        check(b.getBookingStatus() == BookingStatus.CONFIRMED, "booking should be confirmed");
        tc16BookingId = b.getBookingId();
        checkMoney(service.getInvoice(tc16BookingId).getTotalAmount(), "25500.00");
    }

    private static void tc17() throws Exception {
        login("nimal.perera@gmail.com");
        expectMessage(() -> service.createBooking(1, LocalDate.of(2027, 3, 11), LocalDate.of(2027, 3, 12), 1),
                "The property is already booked for some of these dates.");
    }

    private static void tc18() throws Exception {
        login("nimal.perera@gmail.com");
        expectMessage(() -> service.createBooking(1, LocalDate.of(2027, 4, 2), LocalDate.of(2027, 4, 3), 1),
                "The host has marked some of these dates as unavailable.");
    }

    private static void tc19() throws Exception {
        login("nimal.perera@gmail.com");
        expectMessage(() -> service.createBooking(2, LocalDate.of(2027, 7, 1), LocalDate.of(2027, 7, 3), 3),
                "This property allows a maximum of 2 guests.");
    }

    private static void tc20() throws Exception {
        login("nimal.perera@gmail.com");
        expectMessage(() -> service.createBooking(1, LocalDate.of(2027, 7, 5), LocalDate.of(2027, 7, 3), 1),
                "Check-out date must be after check-in date.");
        LocalDate yesterday = LocalDate.now().minusDays(1);
        expectMessage(() -> service.createBooking(1, yesterday, yesterday.plusDays(2), 1),
                "Check-in date cannot be in the past.");
    }

    private static void tc21() throws Exception {
        login("nimal.perera@gmail.com");
        expectMessage(() -> service.createBooking(5, LocalDate.of(2027, 7, 1), LocalDate.of(2027, 7, 3), 1),
                "This property is not available for booking.");
        expectMessage(() -> service.createBooking(6, LocalDate.of(2027, 7, 1), LocalDate.of(2027, 7, 3), 1),
                "This property is not available for booking.");
    }

    private static void tc22() throws Exception {
        login("saman.perera@gmail.com");
        expectMessage(() -> service.createBooking(1, LocalDate.of(2027, 7, 1), LocalDate.of(2027, 7, 3), 1),
                "You do not have permission to do this.");
    }

    private static void tc23() throws Exception {
        int missing = scalarInt("SELECT COUNT(*) FROM bookings b LEFT JOIN invoices i ON i.booking_id = b.booking_id "
                + "WHERE b.booking_status = 'confirmed' AND i.invoice_id IS NULL");
        check(missing == 0, "confirmed bookings without an invoice: " + missing);
    }

    // ---- Service: cancel ----

    private static void tc24() throws Exception {
        check(tc16BookingId > 0, "needs the TC16 booking");
        login("nimal.perera@gmail.com");
        service.cancelAsGuest(tc16BookingId, "Change of plans");
        check(bookingDAO.findById(tc16BookingId).getBookingStatus() == BookingStatus.CANCELLED, "should be cancelled");
        login("kamal.silva@gmail.com");
        Booking b = service.createBooking(1, JUN_1, JUN_4, 2);
        check(b.getBookingId() > 0, "user 2 should book the released dates");
    }

    private static void tc25() throws Exception {
        login("kamal.silva@gmail.com");
        expectMessage(() -> service.cancelAsGuest(5, "Not mine"), "You can only cancel your own bookings.");
    }

    private static void tc26() throws Exception {
        login("nimal.perera@gmail.com");
        expectMessage(() -> service.cancelAsGuest(1, "Too late"), "Only confirmed bookings can be cancelled.");
        LocalDate today = LocalDate.now();
        Booking b = service.createBooking(1, today, today.plusDays(1), 1);
        expectMessage(() -> service.cancelAsGuest(b.getBookingId(), "Same day"),
                "Bookings can only be cancelled before the check-in date.");
    }

    private static void tc27() throws Exception {
        login("nimal.perera@gmail.com");
        expectMessage(() -> service.cancelAsGuest(5, "   "), "Please enter a reason for cancelling.");
    }

    private static void tc28() throws Exception {
        login("iresha.silva@gmail.com");
        expectMessage(() -> service.cancelAsHost(5, "Maintenance"), "You can only cancel bookings for your own properties.");
    }

    private static void tc29() throws Exception {
        login("saman.perera@gmail.com");
        service.cancelAsHost(5, "Maintenance");
        Booking b = bookingDAO.findById(5);
        check(b.getBookingStatus() == BookingStatus.CANCELLED, "booking 5 should be cancelled");
        check(b.getCancelledBy() != null && b.getCancelledBy() == 4, "cancelled_by should be 4");
        check(!bookingDAO.hasOverlap(1, LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 13)), "dates should be bookable again");
    }

    // ---- helpers ----

    private interface Check {
        void run() throws Exception;
    }

    private interface SqlWork {
        void run(Connection con) throws Exception;
    }

    private static void run(String id, Check c) {
        try {
            c.run();
            passed++;
            System.out.println("[PASS] " + id);
        } catch (Throwable t) {
            failed++;
            System.out.println("[FAIL] " + id + ": " + t.getMessage());
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkMoney(BigDecimal actual, String expected) {
        check(actual != null && actual.compareTo(new BigDecimal(expected)) == 0, "expected " + expected + ", got " + actual);
    }

    private static void expectMessage(Check c, String expected) throws Exception {
        try {
            c.run();
        } catch (ValidationException e) {
            check(expected.equals(e.getMessage()), "expected \"" + expected + "\", got \"" + e.getMessage() + "\"");
            return;
        }
        throw new AssertionError("expected \"" + expected + "\" but no error was thrown");
    }

    private static void expectTriggerError(Connection con, String sql) throws SQLException {
        try (Statement st = con.createStatement()) {
            st.executeUpdate(sql);
        } catch (SQLException e) {
            check("45000".equals(e.getSQLState()), "expected a trigger error (45000), got " + e.getSQLState() + ": " + e.getMessage());
            return;
        }
        throw new AssertionError("expected a trigger error but the statement succeeded: " + sql);
    }

    private static void inRolledBackTransaction(SqlWork work) throws Exception {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                work.run(con);
            } finally {
                con.rollback();
                con.setAutoCommit(true);
            }
        }
    }

    private static int scalarInt(String sql) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static String scalarString(String sql) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getString(1);
        }
    }

    private static void login(String email) throws Exception {
        auth.logout();
        auth.login(email, PASSWORD);
    }

    private static List<Integer> bookingIds(List<Booking> list) {
        List<Integer> out = new ArrayList<>();
        for (Booking b : list) {
            out.add(b.getBookingId());
        }
        return out;
    }
}
