package lk.homestay;

import lk.homestay.dao.PropertyDAO;
import lk.homestay.dao.impl.MySqlBookingDAO;
import lk.homestay.dao.impl.MySqlPropertyDAO;
import lk.homestay.model.Booking;
import lk.homestay.model.Facility;
import lk.homestay.model.Property;
import lk.homestay.model.UnavailablePeriod;
import lk.homestay.service.AuthService;
import lk.homestay.service.BookingService;
import lk.homestay.service.PropertyService;
import lk.homestay.util.ValidationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Member 4 console checks (spec 04, section 13). Reset the database first:
 * 01_schema.sql, 02_fixes.sql, 03_test_data.sql. Checks run in order and share state.
 *
 * TC01, TC02 and TC12 are the required service-only tests. The others are the service side of
 * the screen tests, so the rules can be checked without clicking through the UI.
 * TC14 to TC16 check the BookingService calls that HostBookingsPanel makes.
 * TC18 is a screen check done by hand through DevLauncher, so it is reported as SKIP.
 */
public class PropertyChecks {
    private static final String PASSWORD = "Test@123";

    private static final PropertyService service = new PropertyService();
    private static final PropertyDAO dao = new MySqlPropertyDAO();
    private static final AuthService auth = new AuthService();
    private static final BookingService bookings = new BookingService();

    private static int passed;
    private static int failed;
    private static int skipped;

    public static void main(String[] args) {
        run("M4-TC01", PropertyChecks::tc01);
        run("M4-TC02", PropertyChecks::tc02);
        run("M4-TC03", PropertyChecks::tc03);
        run("M4-TC04", PropertyChecks::tc04);
        run("M4-TC05", PropertyChecks::tc05);
        run("M4-TC06", PropertyChecks::tc06);
        run("M4-TC07", PropertyChecks::tc07);
        run("M4-TC08", PropertyChecks::tc08);
        run("M4-TC09", PropertyChecks::tc09);
        run("M4-TC10", PropertyChecks::tc10);
        run("M4-TC11", PropertyChecks::tc11);
        run("M4-TC12", PropertyChecks::tc12);
        run("M4-TC13", PropertyChecks::tc13);
        run("M4-TC14", PropertyChecks::tc14);
        run("M4-TC15", PropertyChecks::tc15);
        run("M4-TC16", PropertyChecks::tc16);
        run("M4-TC17", PropertyChecks::tc17);
        skip("M4-TC18", "screen check, run by hand through DevLauncher");

        System.out.printf("%nSummary: %d passed, %d failed, %d skipped%n", passed, failed, skipped);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // findById(1): 4 facilities, 2 photos (cover first), host name "Saman Perera"
    private static void tc01() {
        Property p = dao.findById(1);
        check(p != null, "property 1 should exist");
        check(p.getFacilities() != null && p.getFacilities().size() == 4,
                "expected 4 facilities, got " + (p.getFacilities() == null ? 0 : p.getFacilities().size()));
        check(p.getPhotos() != null && p.getPhotos().size() == 2, "expected 2 photos");
        check(p.getPhotos().get(0).isCover(), "first photo should be the cover");
        check("Saman Perera".equals(p.getHostName()), "host name should be Saman Perera, got " + p.getHostName());
    }

    // searchActiveByLocation("Ella") -> property 1 only; findAllActiveWithHost() -> 1, 2, 3, 4, 6 with host names
    private static void tc02() {
        List<Integer> ella = ids(dao.searchActiveByLocation("Ella"));
        check(ella.equals(List.of(1)), "Ella search should return [1], got " + ella);
        List<Property> all = dao.findAllActiveWithHost();
        List<Integer> allIds = ids(all).stream().sorted().collect(Collectors.toList());
        check(allIds.equals(List.of(1, 2, 3, 4, 6)), "active listings should be [1, 2, 3, 4, 6], got " + allIds);
        check(all.stream().allMatch(p -> p.getHostName() != null && !p.getHostName().isBlank()),
                "every listing should carry a host name");
    }

    // Add property with Location empty -> "Property name and location are required."
    private static void tc03() throws Exception {
        login("saman.perera@gmail.com");
        Property p = newProperty("Test House", "", "+94770000000", "5000", 2);
        expectMessage(() -> service.addProperty(p, List.of(), List.of()), "Property name and location are required.");
    }

    // Add "Hikkaduwa Beach House" -> saved as Active; a guest search for "Hikka" finds it
    private static void tc04() throws Exception {
        login("saman.perera@gmail.com");
        Property p = newProperty("Hikkaduwa Beach House", "Hikkaduwa", "+94770000000", "12000", 4);
        List<Integer> facilityIds = facilityIds("Free Wi-Fi", "Sea View");
        check(facilityIds.size() == 2, "Free Wi-Fi and Sea View should exist in facilities");
        int id = service.addProperty(p, facilityIds, List.of("photos/hikkaduwa_cover.jpg"));
        Property saved = dao.findById(id);
        check(saved != null && saved.getActiveStatus() == lk.homestay.model.enums.PropertyStatus.ACTIVE,
                "new property should be Active");
        check(saved.getFacilities().size() == 2, "new property should have 2 facilities");
        check(saved.getPhotos().size() == 1 && saved.getPhotos().get(0).isCover(), "one cover photo expected");
        login("nimal.perera@gmail.com");
        check(ids(service.searchByLocation("Hikka")).contains(id), "guest search for Hikka should find it");
    }

    // Add with price 0 -> "Price must be greater than zero." ("abc" is parsed in the dialog)
    private static void tc05() throws Exception {
        login("saman.perera@gmail.com");
        Property p = newProperty("Zero Price", "Ella", "+94770000000", "0", 2);
        expectMessage(() -> service.addProperty(p, List.of(), List.of()), "Price must be greater than zero.");
    }

    // Edit property 1's description -> a guest sees the new text at once
    private static void tc06() throws Exception {
        login("saman.perera@gmail.com");
        Property p = dao.findById(1);
        p.setDescription("Updated description from TC06.");
        service.updateProperty(p, facilityIdsOf(p));
        login("nimal.perera@gmail.com");
        check("Updated description from TC06.".equals(service.getPropertyDetails(1).getDescription()),
                "guest should see the new description");
    }

    // Edit property 1's maximum guests to 1 -> refused because booking 5 has 2 guests
    private static void tc07() throws Exception {
        login("saman.perera@gmail.com");
        Property p = dao.findById(1);
        p.setMaximumGuests(1);
        expectMessage(() -> service.updateProperty(p, facilityIdsOf(p)),
                "Maximum guests cannot be lower than an existing confirmed booking (2 guests).");
    }

    // Change property 1's price to 9000 -> guest search shows 9000; booking 5's invoice keeps its old price
    private static void tc08() throws Exception {
        login("saman.perera@gmail.com");
        service.setPrice(1, new BigDecimal("9000"));
        login("nimal.perera@gmail.com");
        Property p = service.searchByLocation("Ella").get(0);
        check(p.getPricePerNight().compareTo(new BigDecimal("9000")) == 0, "search should show 9000");
    }

    // Block property 2, 2027-05-01 to 2027-05-03, "Family visit"
    private static void tc09() throws Exception {
        login("saman.perera@gmail.com");
        int id = service.blockDates(2, LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 3), "Family visit");
        check(id > 0, "a new blocked period id expected");
        check(service.getBlockedPeriods(2).stream().anyMatch(u -> u.getUnavailableId() == id),
                "the period should be listed");
        expectMessage(() -> service.blockDates(2, LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 3), null),
                "These dates are already blocked.");
    }

    // Overlap with booking 5; end before start; start yesterday.
    private static void tc10() throws Exception {
        login("saman.perera@gmail.com");
        expectMessage(() -> service.blockDates(1, LocalDate.of(2027, 3, 11), LocalDate.of(2027, 3, 12), null),
                "These dates overlap a confirmed booking.");
        expectMessage(() -> service.blockDates(1, LocalDate.of(2027, 3, 12), LocalDate.of(2027, 3, 11), null),
                "End date must be after start date.");
        LocalDate yesterday = LocalDate.now().minusDays(1);
        expectMessage(() -> service.blockDates(1, yesterday, yesterday.plusDays(3), null),
                "Blocked dates cannot start in the past.");
    }

    // Remove property 1's 2027-04-01 to 2027-04-05 period
    private static void tc11() throws Exception {
        login("saman.perera@gmail.com");
        UnavailablePeriod target = service.getBlockedPeriods(1).stream()
                .filter(u -> LocalDate.of(2027, 4, 1).equals(u.getStartDate())
                        && LocalDate.of(2027, 4, 5).equals(u.getEndDate()))
                .findFirst().orElse(null);
        check(target != null, "seed period 2027-04-01 to 2027-04-05 should exist");
        service.unblockDates(target.getUnavailableId());
        check(service.getBlockedPeriods(1).stream().noneMatch(u -> u.getUnavailableId() == target.getUnavailableId()),
                "the period should be gone");
    }

    // As Iresha (user 5), deactivateProperty(1) -> "You can only manage your own properties."
    private static void tc12() throws Exception {
        login("iresha.silva@gmail.com");
        expectMessage(() -> service.deactivateProperty(1), "You can only manage your own properties.");
    }

    // Deactivate property 2 -> Inactive, guest search "Galle" finds nothing
    private static void tc13() throws Exception {
        login("saman.perera@gmail.com");
        service.deactivateProperty(2);
        check(dao.findById(2).getActiveStatus() == lk.homestay.model.enums.PropertyStatus.INACTIVE,
                "property 2 should be Inactive");
        expectMessage(() -> service.deactivateProperty(2), "This property is already inactive.");
        login("nimal.perera@gmail.com");
        check(service.searchByLocation("Galle").isEmpty(), "guest search for Galle should find nothing");
        expectMessage(() -> service.getPropertyDetails(2), "This property is not available.");
    }

    // Bookings tab as Saman: Upcoming has booking 5 with guest details; Completed has bookings 1 and 2
    private static void tc14() throws Exception {
        login("saman.perera@gmail.com");
        bookings.completePastBookings();
        List<Booking> upcoming = bookings.getHostUpcomingBookings();
        check(bookingIds(upcoming).equals(List.of(5)), "upcoming should be [5], got " + bookingIds(upcoming));
        Booking b = upcoming.get(0);
        check("Nimal Perera".equals(b.getGuestName()) && "0771234567".equals(b.getGuestPhone()), "guest name and phone");
        check(LocalDate.of(2027, 3, 10).equals(b.getCheckInDate()) && LocalDate.of(2027, 3, 13).equals(b.getCheckOutDate()),
                "dates should be 2027-03-10 to 2027-03-13");
        check(b.getNumberOfGuests() == 2, "2 guests expected");
        List<Integer> completed = bookingIds(bookings.getHostCompletedBookings());
        check(completed.equals(List.of(1, 2)), "completed should be [1, 2], got " + completed);
    }

    // Cancel booking 5 with reason "Maintenance": it leaves Upcoming and the dates are bookable again
    private static void tc15() throws Exception {
        login("saman.perera@gmail.com");
        bookings.cancelAsHost(5, "Maintenance");
        check(bookings.getHostUpcomingBookings().stream().noneMatch(b -> b.getBookingId() == 5),
                "booking 5 should leave Upcoming");
        check(!new MySqlBookingDAO().hasOverlap(1, LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 13)),
                "the dates should be bookable again");
    }

    // As Iresha: no upcoming bookings; Completed has bookings 3 and 6
    private static void tc16() throws Exception {
        login("iresha.silva@gmail.com");
        check(bookings.getHostUpcomingBookings().isEmpty(), "Iresha should have no upcoming bookings");
        List<Integer> completed = bookingIds(bookings.getHostCompletedBookings());
        check(completed.equals(List.of(3, 6)), "completed should be [3, 6], got " + completed);
    }

    // As Kavindu (user 7), My Properties -> empty list ("You have no properties yet." in the panel)
    private static void tc17() throws Exception {
        login("kavindu.perera@gmail.com");
        check(service.getMyProperties().isEmpty(), "Kavindu should have no properties");
    }

    // ---- helpers ----

    private interface Check {
        void run() throws Exception;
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

    private static void skip(String id, String why) {
        skipped++;
        System.out.println("[SKIP] " + id + ": " + why);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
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

    private static void login(String email) throws Exception {
        auth.logout();
        auth.login(email, PASSWORD);
    }

    private static Property newProperty(String name, String location, String contact, String price, int maxGuests) {
        Property p = new Property();
        p.setPropertyName(name);
        p.setLocation(location);
        p.setContactInformation(contact);
        p.setPricePerNight(new BigDecimal(price));
        p.setMaximumGuests(maxGuests);
        return p;
    }

    private static List<Integer> ids(List<Property> list) {
        List<Integer> out = new ArrayList<>();
        for (Property p : list) {
            out.add(p.getPropertyId());
        }
        return out;
    }

    private static List<Integer> bookingIds(List<Booking> list) {
        List<Integer> out = new ArrayList<>();
        for (Booking b : list) {
            out.add(b.getBookingId());
        }
        return out;
    }

    private static List<Integer> facilityIds(String... names) {
        List<Integer> out = new ArrayList<>();
        for (Facility f : service.getAllFacilities()) {
            for (String n : names) {
                if (Objects.equals(n, f.getFacilityName())) {
                    out.add(f.getFacilityId());
                }
            }
        }
        return out;
    }

    private static List<Integer> facilityIdsOf(Property p) {
        List<Integer> out = new ArrayList<>();
        if (p.getFacilities() != null) {
            for (Facility f : p.getFacilities()) {
                out.add(f.getFacilityId());
            }
        }
        return out;
    }
}
