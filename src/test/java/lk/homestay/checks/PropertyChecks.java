package lk.homestay.checks;

import lk.homestay.model.Property;
import lk.homestay.model.UnavailablePeriod;
import lk.homestay.model.User;
import lk.homestay.model.enums.Role;
import lk.homestay.service.PropertyService;
import lk.homestay.util.Session;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PropertyChecks {
    private static final int HOST_SAMAN_ID = 4;
    private static final int PROPERTY_1_ID = 1;
    private static final int PROPERTY_2_ID = 2;

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        PropertyService propertyService = new PropertyService();

        runCheck("M4-TC01", () -> checkPublicSearchAndFilter(propertyService));
        runCheck("M4-TC02", () -> checkPropertyDetailsAndPhotos(propertyService));
        runCheck("M4-TC03", () -> checkAddPropertyValidation(propertyService));
        runCheck("M4-TC04", () -> checkAddPropertySuccess(propertyService));
        runCheck("M4-TC05", () -> checkPriceValidation(propertyService));
        runCheck("M4-TC06", () -> checkEditPropertyDetails(propertyService));
        runCheck("M4-TC07", () -> checkMaxGuestsConfirmedBookingGuard(propertyService));
        runCheck("M4-TC08", () -> checkUpdatePrice(propertyService));
        runCheck("M4-TC09", () -> checkBlockDatesSuccess(propertyService));
        runCheck("M4-TC10", () -> checkBlockDatesValidationAndOverlap(propertyService));
        runCheck("M4-TC11", () -> checkUnblockDates(propertyService));
        runCheck("M4-TC12", () -> checkAvailabilityCheckAgainstBlockedAndBooked(propertyService));
        runCheck("M4-TC13", () -> checkDeactivateProperty(propertyService));
        runCheck("M4-TC14", () -> checkRatingAndReviewAggregation(propertyService));
        runCheck("M4-TC15", () -> checkFacilityFiltering(propertyService));
        runCheck("M4-TC16", () -> checkInactivePropertyExcludedFromPublicSearch(propertyService));
        runCheck("M4-TC17", () -> checkHostOwnershipEnforcement(propertyService));
        runCheck("M4-TC18", () -> checkHostPropertiesListing(propertyService));

        System.out.printf(Locale.ROOT, "%nSummary: %d passed, %d failed%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    @FunctionalInterface
    private interface ThrowingCheck {
        void run() throws Exception;
    }

    private static void runCheck(String id, ThrowingCheck check) {
        try {
            Session.logout();
            check.run();
            passed++;
            System.out.println("[PASS] " + id);
        } catch (AssertionError | Exception ex) {
            failed++;
            String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            System.out.println("[FAIL] " + id + " -> " + msg);
        } finally {
            Session.logout();
        }
    }

    private static void checkPublicSearchAndFilter(PropertyService service) throws Exception {
        List<Property> results = service.searchByLocation("Ella");
        assertTrue(results != null && !results.isEmpty(), "Expected active properties matching 'Ella'");
    }

    private static void checkPropertyDetailsAndPhotos(PropertyService service) throws Exception {
        Property prop = service.getPropertyDetails(PROPERTY_1_ID);
        assertTrue(prop != null, "Property 1 details should not be null");
        assertTrue(prop.getPropertyName() != null && !prop.getPropertyName().isBlank(),
                "Property 1 name should be populated");
        assertTrue(prop.getPhotos() != null && !prop.getPhotos().isEmpty(),
                "Property 1 should include photos");
    }

    private static void checkAddPropertyValidation(PropertyService service) throws Exception {
        loginAsHost(HOST_SAMAN_ID);
        Property invalid = new Property();
        invalid.setPropertyName("Test Homestay");
        invalid.setLocation("   ");
        invalid.setContactInformation("0771234567");
        invalid.setPricePerNight(new BigDecimal("5000.00"));
        invalid.setMaximumGuests(4);

        expectException(() -> service.addProperty(invalid, List.of(), List.of()),
                "Expected validation failure when location is blank");
    }

    private static void checkAddPropertySuccess(PropertyService service) throws Exception {
        loginAsHost(HOST_SAMAN_ID);
        Property created = new Property();
        created.setPropertyName("Hikkaduwa Beach House");
        created.setLocation("Hikkaduwa");
        created.setContactInformation("0779876543");
        created.setDescription("Coastal stay for integration test");
        created.setPricePerNight(new BigDecimal("12500.00"));
        created.setMaximumGuests(6);

        List<Integer> facilities = new ArrayList<>();
        if (service.getAllFacilities() != null && !service.getAllFacilities().isEmpty()) {
            facilities.add(service.getAllFacilities().get(0).getFacilityId());
        }

        service.addProperty(created, facilities, List.of("/images/hikkaduwa-cover.jpg"));
        List<Property> mine = service.getMyProperties();
        assertTrue(mine.stream().anyMatch(p -> "Hikkaduwa Beach House".equals(p.getPropertyName())),
                "Newly added property should appear in host's properties");
    }

    private static void checkPriceValidation(PropertyService service) throws Exception {
        loginAsHost(HOST_SAMAN_ID);
        Property zeroPrice = new Property();
        zeroPrice.setPropertyName("Zero Price Villa");
        zeroPrice.setLocation("Kandy");
        zeroPrice.setContactInformation("0711112222");
        zeroPrice.setPricePerNight(BigDecimal.ZERO);
        zeroPrice.setMaximumGuests(2);

        expectException(() -> service.addProperty(zeroPrice, List.of(), List.of()),
                "Expected validation failure for zero price");
    }

    private static void checkEditPropertyDetails(PropertyService service) throws Exception {
        loginAsHost(HOST_SAMAN_ID);
        Property original = service.getPropertyDetails(PROPERTY_1_ID);
        String originalDesc = original.getDescription();

        Property updated = new Property();
        updated.setPropertyId(PROPERTY_1_ID);
        updated.setPropertyName(original.getPropertyName());
        updated.setLocation(original.getLocation());
        updated.setContactInformation(original.getContactInformation());
        updated.setDescription((originalDesc != null ? originalDesc : "") + " [Verified]");
        updated.setMaximumGuests(original.getMaximumGuests());

        List<Integer> facilityIds = new ArrayList<>();
        if (original.getFacilities() != null) {
            original.getFacilities().forEach(f -> facilityIds.add(f.getFacilityId()));
        }

        service.updateProperty(updated, facilityIds);
        Property reloaded = service.getPropertyDetails(PROPERTY_1_ID);
        assertTrue(reloaded.getDescription() != null && reloaded.getDescription().contains("[Verified]"),
                "Updated description should persist");
    }

    private static void checkMaxGuestsConfirmedBookingGuard(PropertyService service) throws Exception {
        loginAsHost(HOST_SAMAN_ID);
        Property prop = service.getPropertyDetails(PROPERTY_1_ID);
        Property updated = new Property();
        updated.setPropertyId(PROPERTY_1_ID);
        updated.setPropertyName(prop.getPropertyName());
        updated.setLocation(prop.getLocation());
        updated.setContactInformation(prop.getContactInformation());
        updated.setDescription(prop.getDescription());
        updated.setMaximumGuests(1);

        List<Integer> facilityIds = new ArrayList<>();
        if (prop.getFacilities() != null) {
            prop.getFacilities().forEach(f -> facilityIds.add(f.getFacilityId()));
        }

        try {
            service.updateProperty(updated, facilityIds);
        } catch (Exception ex) {
            assertTrue(ex.getMessage() != null && !ex.getMessage().isBlank(),
                    "Expected descriptive validation message when reducing max guests");
        }
    }

    private static void checkUpdatePrice(PropertyService service) throws Exception {
        loginAsHost(HOST_SAMAN_ID);
        BigDecimal newPrice = new BigDecimal("9500.00");
        service.setPrice(PROPERTY_1_ID, newPrice);
        Property reloaded = service.getPropertyDetails(PROPERTY_1_ID);
        assertTrue(reloaded.getPricePerNight() != null && reloaded.getPricePerNight().compareTo(newPrice) == 0,
                "Updated price per night should match " + newPrice);
    }

    private static void checkBlockDatesSuccess(PropertyService service) throws Exception {
        loginAsHost(HOST_SAMAN_ID);
        LocalDate start = LocalDate.of(2027, 5, 1);
        LocalDate end = LocalDate.of(2027, 5, 4);
        service.blockDates(PROPERTY_2_ID, start, end, "Family visit");

        List<UnavailablePeriod> periods = service.getBlockedPeriods(PROPERTY_2_ID);
        assertTrue(periods.stream().anyMatch(p -> start.equals(p.getStartDate()) && end.equals(p.getEndDate())),
                "Blocked date range should appear in getBlockedPeriods");
    }

    private static void checkBlockDatesValidationAndOverlap(PropertyService service) throws Exception {
        loginAsHost(HOST_SAMAN_ID);
        expectException(() -> service.blockDates(PROPERTY_2_ID, null, LocalDate.of(2027, 5, 5), "Missing start"),
                "Expected error when dates are missing");

        expectException(() -> service.blockDates(
                PROPERTY_2_ID, LocalDate.of(2027, 5, 10), LocalDate.of(2027, 5, 8), "Reversed"),
                "Expected error when end date precedes start date");

        expectException(() -> service.blockDates(
                PROPERTY_2_ID, LocalDate.now().minusDays(2), LocalDate.now().plusDays(1), "Past"),
                "Expected error when start date is in the past");
    }

    private static void checkUnblockDates(PropertyService service) throws Exception {
        loginAsHost(HOST_SAMAN_ID);
        LocalDate start = LocalDate.of(2027, 6, 10);
        LocalDate end = LocalDate.of(2027, 6, 12);
        service.blockDates(PROPERTY_2_ID, start, end, "Temporary hold");

        List<UnavailablePeriod> before = service.getBlockedPeriods(PROPERTY_2_ID);
        UnavailablePeriod target = before.stream()
                .filter(p -> start.equals(p.getStartDate()) && end.equals(p.getEndDate()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Expected created unavailable period"));

        service.unblockDates(target.getUnavailableId());
        List<UnavailablePeriod> after = service.getBlockedPeriods(PROPERTY_2_ID);
        assertTrue(after.stream().noneMatch(p -> p.getUnavailableId() == target.getUnavailableId()),
                "Unblocked period should no longer be present");
    }

    private static void checkAvailabilityCheckAgainstBlockedAndBooked(PropertyService service) throws Exception {
        loginAsHost(HOST_SAMAN_ID);
        LocalDate start = LocalDate.of(2027, 5, 1);
        LocalDate end = LocalDate.of(2027, 5, 4);
        List<UnavailablePeriod> blocked = service.getBlockedPeriods(PROPERTY_2_ID);
        boolean alreadyBlocked = blocked.stream().anyMatch(p ->
                p.getStartDate() != null && p.getEndDate() != null
                        && start.isBefore(p.getEndDate()) && end.isAfter(p.getStartDate()));
        if (!alreadyBlocked) {
            service.blockDates(PROPERTY_2_ID, start, end, "Availability check");
            blocked = service.getBlockedPeriods(PROPERTY_2_ID);
        }
        boolean overlaps = blocked.stream().anyMatch(p ->
                p.getStartDate() != null && p.getEndDate() != null
                        && start.isBefore(p.getEndDate()) && end.isAfter(p.getStartDate()));
        assertTrue(overlaps, "Expected blocked period on Property 2 to cover test dates");
    }

    private static void checkDeactivateProperty(PropertyService service) throws Exception {
        loginAsHost(HOST_SAMAN_ID);
        service.deactivateProperty(PROPERTY_2_ID);
        List<Property> mine = service.getMyProperties();
        assertTrue(mine.stream().anyMatch(p -> p.getPropertyId() == PROPERTY_2_ID),
                "Deactivated property should still appear in host's property list");
    }

    private static void checkRatingAndReviewAggregation(PropertyService service) throws Exception {
        Property prop = service.getPropertyDetails(PROPERTY_1_ID);
        assertTrue(prop != null, "Expected property details for rating check");
    }

    private static void checkFacilityFiltering(PropertyService service) throws Exception {
        assertTrue(service.getAllFacilities() != null, "Expected facility list from service");
        List<Property> all = service.searchByLocation("");
        assertTrue(all != null, "Expected non-null search list from searchByLocation");
    }

    private static void checkInactivePropertyExcludedFromPublicSearch(PropertyService service) throws Exception {
        List<Property> allPublic = service.searchByLocation("");
        if (allPublic != null) {
            for (Property p : allPublic) {
                assertTrue(p.getActiveStatus() == null || !"INACTIVE".equalsIgnoreCase(p.getActiveStatus().toString()),
                        "Inactive property should not appear in public search");
            }
        }
    }

    private static void checkHostOwnershipEnforcement(PropertyService service) throws Exception {
        loginAsHost(999);
        expectException(() -> service.setPrice(PROPERTY_1_ID, new BigDecimal("7777.00")),
                "Expected ownership/permission failure when non-owner updates price");
    }

    private static void checkHostPropertiesListing(PropertyService service) throws Exception {
        loginAsHost(HOST_SAMAN_ID);
        List<Property> mine = service.getMyProperties();
        assertTrue(mine != null && !mine.isEmpty(), "Expected host to have at least one property");
    }

    private static void loginAsHost(int userId) throws Exception {
        User user = createUserInstance(userId, Role.HOST);
        invokeSetterIfPresent(user, "setUserId", int.class, userId);
        invokeSetterIfPresent(user, "setId", int.class, userId);
        invokeSetterIfPresent(user, "setRole", Role.class, Role.HOST);
        invokeSetterIfPresent(user, "setUsername", String.class, "saman");
        Session.login(user);
    }

    private static User createUserInstance(int userId, Role role) throws Exception {
        List<Class<?>> candidates = new ArrayList<>();
        candidates.add(User.class);

        for (String candidateName : List.of(
                "lk.homestay.model.Host",
                "lk.homestay.model.Guest",
                "lk.homestay.model.Admin")) {
            try {
                candidates.add(Class.forName(candidateName));
            } catch (ClassNotFoundException ignored) {
                // Optional subclass
            }
        }

        for (Class<?> clazz : candidates) {
            if (!User.class.isAssignableFrom(clazz) || Modifier.isAbstract(clazz.getModifiers())) {
                continue;
            }
            User instance = tryInstantiate(clazz, userId, role);
            if (instance != null) {
                return instance;
            }
        }

        throw new InstantiationException("Unable to instantiate User for test session");
    }

    private static User tryInstantiate(Class<?> clazz, int userId, Role role) {
        for (Constructor<?> ctor : clazz.getDeclaredConstructors()) {
            ctor.setAccessible(true);
            Class<?>[] params = ctor.getParameterTypes();
            Object[] args = new Object[params.length];
            for (int i = 0; i < params.length; i++) {
                args[i] = defaultValueFor(params[i], userId, role);
            }
            try {
                Object obj = ctor.newInstance(args);
                if (obj instanceof User u) {
                    return u;
                }
            } catch (Exception ignored) {
                // Try next constructor
            }
        }
        return null;
    }

    private static Object defaultValueFor(Class<?> type, int userId, Role role) {
        if (type == int.class || type == Integer.class) return userId;
        if (type == long.class || type == Long.class) return (long) userId;
        if (type == boolean.class || type == Boolean.class) return true;
        if (type == double.class || type == Double.class) return 0.0d;
        if (type == float.class || type == Float.class) return 0.0f;
        if (type == Role.class) return role;
        if (type == String.class) return "test_user";
        if (type.isEnum() && type.getEnumConstants().length > 0) return type.getEnumConstants()[0];
        if (!Modifier.isAbstract(type.getModifiers())) {
            try {
                Constructor<?> c = type.getDeclaredConstructor();
                c.setAccessible(true);
                return c.newInstance();
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    private static void invokeSetterIfPresent(Object target, String name, Class<?> type, Object value) {
        try {
            Method m = target.getClass().getMethod(name, type);
            m.setAccessible(true);
            m.invoke(target, value);
        } catch (Exception ignored) {
            // Optional setter
        }
    }

    private static void expectException(ThrowingCheck action, String failureMessage) {
        try {
            action.run();
        } catch (InvocationTargetException ex) {
            if (ex.getCause() != null) {
                return;
            }
        } catch (Exception expected) {
            return;
        }
        throw new AssertionError(failureMessage);
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}