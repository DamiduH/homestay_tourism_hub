package lk.homestay;

import lk.homestay.dao.impl.MySqlBookingDAO;
import lk.homestay.dao.impl.MySqlComplaintDAO;
import lk.homestay.dao.impl.MySqlPropertyDAO;
import lk.homestay.dao.impl.MySqlReportDAO;
import lk.homestay.dao.impl.MySqlReviewDAO;
import lk.homestay.dao.impl.MySqlUserDAO;
import lk.homestay.model.Complaint;
import lk.homestay.model.Property;
import lk.homestay.model.Report;
import lk.homestay.model.Review;
import lk.homestay.model.User;
import lk.homestay.model.enums.AccountStatus;
import lk.homestay.model.enums.PropertyStatus;
import lk.homestay.model.enums.ComplaintStatus;
import lk.homestay.model.enums.ReportItemType;
import lk.homestay.model.enums.ReportStatus;
import lk.homestay.model.enums.ReviewVisibility;
import lk.homestay.model.enums.Role;
import lk.homestay.service.AdminService;
import lk.homestay.service.AuthService;
import lk.homestay.service.PropertyService;
import lk.homestay.service.ReviewService;
import lk.homestay.util.ValidationException;

import java.time.LocalDate;
import java.util.List;

/**
 * Member 6 console checks (spec 06, section 13), at service level. Reset the database first:
 * 01_schema.sql, 02_fixes.sql, 03_test_data.sql. Checks run in order and change the data.
 * The window and button parts of the test cases are checked by hand.
 */
public class AdminChecks {
    private static final String PASSWORD = "Test@123";
    private static final String ADMIN = "admin@homestayhub.lk";
    private static final String NIMAL = "nimal.perera@gmail.com";
    private static final String KAMAL = "kamal.silva@gmail.com";
    private static final String THARINDU = "tharindu.fernando@gmail.com";
    private static final String SAMAN = "saman.perera@gmail.com";
    private static final String NO_PERMISSION = "You do not have permission to do this.";
    private static final String DEACTIVATED = "Your account has been deactivated. Please contact the administrator.";

    private static final AdminService service = new AdminService();
    private static final AuthService auth = new AuthService();

    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("M6-TC01", AdminChecks::tc01);
        run("M6-TC02", AdminChecks::tc02);
        run("M6-TC03", AdminChecks::tc03);
        run("M6-TC04", AdminChecks::tc04);
        run("M6-TC05", AdminChecks::tc05);
        run("M6-TC06", AdminChecks::tc06);
        run("M6-TC07", AdminChecks::tc07);
        run("M6-TC08", AdminChecks::tc08);
        run("M6-TC09", AdminChecks::tc09);
        run("M6-TC10", AdminChecks::tc10);
        run("M6-TC11", AdminChecks::tc11);
        run("M6-TC12", AdminChecks::tc12);
        run("M6-TC13", AdminChecks::tc13);
        run("M6-TC14", AdminChecks::tc14);
        run("Not found messages", AdminChecks::notFound);
        run("Row changed by someone else", AdminChecks::changedBySomeoneElse);
        run("Stale updates are rejected", AdminChecks::staleUpdates);
        run("Host deactivate and reactivate", AdminChecks::hostDeactivateReactivate);
        run("Complaint 2000 character boundary", AdminChecks::complaintBoundary);
        run("Describe user, review and null", AdminChecks::describeItems);
        run("Deactivated user keeps bookings and reviews", AdminChecks::deactivatedKeepsData);

        System.out.printf("%nSummary: %d passed, %d failed%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    /** Every method refuses a guest, a host and nobody logged in. */
    private static void tc01() throws Exception {
        for (String email : new String[]{NIMAL, SAMAN, null}) {
            auth.logout();
            if (email != null) {
                auth.login(email, PASSWORD);
            }
            expectMessage(service::getAllGuestsAndHosts, NO_PERMISSION);
            expectMessage(() -> service.deactivateUser(2), NO_PERMISSION);
            expectMessage(() -> service.reactivateUser(3), NO_PERMISSION);
            expectMessage(service::getActiveListings, NO_PERMISSION);
            expectMessage(() -> service.getListingDetails(1), NO_PERMISSION);
            expectMessage(() -> service.removeListing(1), NO_PERMISSION);
            expectMessage(service::getAllReviews, NO_PERMISSION);
            expectMessage(() -> service.removeReview(1), NO_PERMISSION);
            expectMessage(() -> service.getComplaints(null), NO_PERMISSION);
            expectMessage(() -> service.resolveComplaint(1, "x"), NO_PERMISSION);
            expectMessage(() -> service.getReports(null), NO_PERMISSION);
            expectMessage(() -> service.markReportReviewed(1), NO_PERMISSION);
            expectMessage(() -> service.describeReportedItem(new Report()), NO_PERMISSION);
        }
    }

    private static void tc02() throws Exception {
        login(ADMIN);
        List<User> users = service.getAllGuestsAndHosts();
        checkIds(users.stream().map(User::getUserId).toList(), 1, 2, 3, 4, 5, 6, 7);
        check(users.stream().noneMatch(u -> u.getRole() == Role.ADMIN), "an admin is listed");
    }

    private static void tc03() throws Exception {
        login(ADMIN);
        service.deactivateUser(2);
        check(statusOf(2) == AccountStatus.DEACTIVATED, "user 2 should be deactivated");
        expectMessage(() -> login(KAMAL), DEACTIVATED);
        login(ADMIN);
        service.reactivateUser(2);
    }

    private static void tc04() throws Exception {
        login(ADMIN);
        expectMessage(() -> service.deactivateUser(8), "Administrator accounts cannot be deactivated.");
        expectMessage(() -> service.deactivateUser(3), "This account is already deactivated.");
    }

    private static void tc05() throws Exception {
        login(ADMIN);
        expectMessage(() -> service.reactivateUser(1), "Only deactivated accounts can be reactivated.");
        service.reactivateUser(3);
        login(THARINDU);
        login(ADMIN);
        service.deactivateUser(3);
    }

    private static void tc06() throws Exception {
        login(ADMIN);
        service.deactivateUser(4);
        checkIds(guestSearch("Ella"));
        login(ADMIN);
        service.reactivateUser(4);
        checkIds(guestSearch("Ella"), 1);
    }

    private static void tc07() throws Exception {
        login(ADMIN);
        List<Property> listings = service.getActiveListings();
        checkIds(listings.stream().map(Property::getPropertyId).toList(), 1, 2, 3, 4, 6);
        check(listings.stream().allMatch(p -> p.getHostName() != null && p.getHostPhone() != null),
                "every listing should have the host name and phone");
        Property details = service.getListingDetails(1);
        check(details.getDescription() != null && details.getContactInformation() != null, "description or contact missing");
        check(details.getFacilities().size() == 4, "expected 4 facilities, got " + details.getFacilities().size());
    }

    private static void tc08() throws Exception {
        login(ADMIN);
        service.removeListing(2);
        expectMessage(() -> service.removeListing(2), "This listing is already removed or inactive.");
        checkIds(guestSearch("Galle"));
        checkIds(guestSearch("Ella"), 1);
    }

    private static void tc09() throws Exception {
        login(ADMIN);
        service.removeReview(1);
        checkIds(service.getAllReviews().stream()
                .filter(r -> r.getVisibilityStatus() == ReviewVisibility.HIDDEN).map(Review::getReviewId).toList(), 1);
        expectMessage(() -> service.removeReview(1), "This review has already been removed.");
        ReviewService reviews = new ReviewService(new MySqlBookingDAO(), new MySqlPropertyDAO());
        check(reviews.getVisibleReviews(1).isEmpty(), "review 1 should not show on property 1");
        login(SAMAN);
        checkIds(reviews.getReviewsForMyProperties().stream().map(Review::getReviewId).toList(), 2);
    }

    private static void tc10() throws Exception {
        login(ADMIN);
        List<Complaint> all = service.getComplaints(null);
        checkIds(all.stream().map(Complaint::getComplaintId).sorted().toList(), 1, 2, 3);
        check(all.stream().allMatch(c -> c.getSubmittedByName() != null && c.getCategory() != null
                && c.getSubmissionDate() != null), "complainant, category or date missing");
        checkIds(complaintIds(ComplaintStatus.OPEN), 1, 2);
        checkIds(complaintIds(ComplaintStatus.RESOLVED), 3);
    }

    private static void tc11() throws Exception {
        login(ADMIN);
        expectMessage(() -> service.resolveComplaint(1, "  "), "Please enter the resolution details.");
        expectMessage(() -> service.resolveComplaint(1, "x".repeat(2001)),
                "Resolution details must be 2000 characters or fewer.");
        service.resolveComplaint(1, "  Host refunded the cleaning fee.  ");
        Complaint resolved = new MySqlComplaintDAO().findById(1);
        check(resolved.getComplaintStatus() == ComplaintStatus.RESOLVED, "complaint 1 should be resolved");
        check("Host refunded the cleaning fee.".equals(resolved.getResolutionDetails()), "details not saved trimmed");
        check(LocalDate.now().equals(resolved.getResolutionDate().toLocalDate()), "resolution date should be today");
        expectMessage(() -> service.resolveComplaint(3, "x"), "Only open complaints can be resolved.");
    }

    private static void tc12() throws Exception {
        login(ADMIN);
        checkIds(reportIds(ReportStatus.PENDING), 1, 2);
        checkIds(reportIds(null), 1, 2, 3);
        checkText(service.describeReportedItem(new MySqlReportDAO().findById(1)),
                "Property #1: Ella Gap Panoramic Bungalow (host Saman Perera, active)");
        service.markReportReviewed(1);
        checkIds(reportIds(ReportStatus.REVIEWED), 1, 3);
    }

    private static void tc13() throws Exception {
        login(ADMIN);
        Report report = new MySqlReportDAO().findById(2);
        checkText(service.describeReportedItem(report), "User #3: Tharindu Fernando (guest, deactivated)");
        expectMessage(() -> service.deactivateUser(report.getReportedItemId()), "This account is already deactivated.");
    }

    private static void tc14() throws Exception {
        login(ADMIN);
        expectMessage(() -> service.markReportReviewed(3), "This report has already been reviewed.");
        checkText(service.describeReportedItem(new MySqlReportDAO().findById(3)),
                "Review #1 by Nimal Perera, 5/5: \"Very good property and friendly host.\" (hidden)");
    }

    private static void notFound() throws Exception {
        login(ADMIN);
        expectMessage(() -> service.deactivateUser(999), "User not found.");
        expectMessage(() -> service.reactivateUser(999), "User not found.");
        expectMessage(() -> service.getListingDetails(999), "Property not found.");
        expectMessage(() -> service.removeListing(999), "Property not found.");
        expectMessage(() -> service.removeReview(999), "Review not found.");
        expectMessage(() -> service.resolveComplaint(999, "x"), "Complaint not found.");
        expectMessage(() -> service.markReportReviewed(999), "Report not found.");
        checkText(describeMissing(ReportItemType.PROPERTY), "Property #999 no longer exists.");
        checkText(describeMissing(ReportItemType.USER), "User #999 no longer exists.");
        checkText(describeMissing(ReportItemType.REVIEW), "Review #999 no longer exists.");
    }

    /** A DAO update that changes no row must not look like a success. */
    private static void changedBySomeoneElse() throws Exception {
        login(ADMIN);
        AdminService stale = new AdminService(new MySqlUserDAO() {
            @Override
            public boolean updateStatus(int userId, AccountStatus status) {
                return false;
            }
        }, new MySqlPropertyDAO(), new MySqlReviewDAO(), new MySqlComplaintDAO(), new MySqlReportDAO());
        expectMessage(() -> stale.deactivateUser(1), "This item was changed by someone else. Please refresh.");
    }

    /** Repeated updates must not look like a success: the DAO changes no row when already in the target state. */
    private static void staleUpdates() throws Exception {
        login(ADMIN);
        String stale = "This item was changed by someone else. Please refresh.";
        MySqlUserDAO userDao = new MySqlUserDAO();
        AdminService users = new AdminService(new MySqlUserDAO() {
            @Override
            public User findById(int userId) {
                User u = super.findById(userId);
                u.setAccountStatus(AccountStatus.DEACTIVATED); // pretend it is still deactivated
                return u;
            }
        }, new MySqlPropertyDAO(), new MySqlReviewDAO(), new MySqlComplaintDAO(), new MySqlReportDAO());
        expectMessage(() -> users.reactivateUser(1), stale);
        check(!userDao.updateStatus(1, AccountStatus.ACTIVE), "DAO should change no row for user 1");
        check(statusOf(1) == AccountStatus.ACTIVE, "user 1 should still be active");

        AdminService properties = new AdminService(new MySqlUserDAO(), new MySqlPropertyDAO() {
            @Override
            public Property findById(int propertyId) {
                Property p = super.findById(propertyId);
                p.setActiveStatus(PropertyStatus.ACTIVE); // pretend it is still active
                return p;
            }
        }, new MySqlReviewDAO(), new MySqlComplaintDAO(), new MySqlReportDAO());
        expectMessage(() -> properties.removeListing(2), stale); // property 2 was removed in TC08

        AdminService reviews = new AdminService(new MySqlUserDAO(), new MySqlPropertyDAO(), new MySqlReviewDAO() {
            @Override
            public Review findById(int reviewId) {
                Review r = super.findById(reviewId);
                r.setVisibilityStatus(ReviewVisibility.VISIBLE); // pretend it is still visible
                return r;
            }
        }, new MySqlComplaintDAO(), new MySqlReportDAO());
        expectMessage(() -> reviews.removeReview(1), stale); // review 1 was hidden in TC09

        AdminService reports = new AdminService(new MySqlUserDAO(), new MySqlPropertyDAO(), new MySqlReviewDAO(),
                new MySqlComplaintDAO(), new MySqlReportDAO() {
            @Override
            public Report findById(int reportId) {
                Report r = super.findById(reportId);
                r.setReportStatus(ReportStatus.PENDING); // pretend it is still pending
                return r;
            }
        });
        expectMessage(() -> reports.markReportReviewed(3), stale);
    }

    private static void hostDeactivateReactivate() throws Exception {
        login(ADMIN);
        User host = service.getAllGuestsAndHosts().stream()
                .filter(u -> u.getRole() == Role.HOST && u.getAccountStatus() == AccountStatus.ACTIVE)
                .findFirst().orElseThrow(() -> new AssertionError("no active host"));
        service.deactivateUser(host.getUserId());
        check(statusOf(host.getUserId()) == AccountStatus.DEACTIVATED, "host should be deactivated");
        expectMessage(() -> login(host.getEmail()), DEACTIVATED);
        login(ADMIN);
        service.reactivateUser(host.getUserId());
        check(statusOf(host.getUserId()) == AccountStatus.ACTIVE, "host should be active again");
        login(host.getEmail());
    }

    private static void complaintBoundary() throws Exception {
        login(ADMIN);
        service.resolveComplaint(2, "x".repeat(2000));
        Complaint resolved = new MySqlComplaintDAO().findById(2);
        check(resolved.getComplaintStatus() == ComplaintStatus.RESOLVED, "complaint 2 should be resolved");
        check(resolved.getResolutionDetails().length() == 2000, "all 2000 characters should be saved");
    }

    private static void describeItems() throws Exception {
        login(ADMIN);
        checkText(describeExisting(ReportItemType.USER, 1), "User #1: Nimal Perera (guest, active)");
        String review = describeExisting(ReportItemType.REVIEW, 2);
        check(review.startsWith("Review #2 by ") && review.endsWith("(visible)"), "unexpected review text: " + review);
        expectMessage(() -> service.describeReportedItem(null), "Report not found.");
    }

    private static void deactivatedKeepsData() throws Exception {
        login(ADMIN);
        int bookingsBefore = new MySqlBookingDAO().findByGuest(1).size();
        int reviewsBefore = guestReviewCount("Nimal Perera");
        check(bookingsBefore > 0 && reviewsBefore > 0, "guest 1 should have bookings and reviews");
        service.deactivateUser(1);
        check(new MySqlBookingDAO().findByGuest(1).size() == bookingsBefore, "bookings should be unchanged");
        check(guestReviewCount("Nimal Perera") == reviewsBefore, "reviews should be unchanged");
        service.reactivateUser(1);
    }

    private static int guestReviewCount(String guestName) throws Exception {
        return (int) service.getAllReviews().stream().filter(r -> guestName.equals(r.getGuestName())).count();
    }

    private static String describeExisting(ReportItemType type, int itemId) throws Exception {
        Report report = new Report();
        report.setReportedItemType(type);
        report.setReportedItemId(itemId);
        return service.describeReportedItem(report);
    }
    // ---- Helpers ----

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
            System.out.println("[FAIL] " + id + ": " + t);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkText(String actual, String expected) {
        check(expected.equals(actual), "expected \"" + expected + "\", got \"" + actual + "\"");
    }

    private static void checkIds(List<Integer> actual, Integer... expected) {
        check(actual.equals(List.of(expected)), "expected ids " + List.of(expected) + ", got " + actual);
    }

    private static void expectMessage(Check c, String expected) throws Exception {
        try {
            c.run();
        } catch (ValidationException e) {
            checkText(e.getMessage(), expected);
            return;
        }
        throw new AssertionError("expected \"" + expected + "\" but no error was thrown");
    }

    private static void login(String email) throws Exception {
        auth.logout();
        auth.login(email, PASSWORD);
    }

    private static List<Integer> guestSearch(String location) throws Exception {
        login(NIMAL);
        return new PropertyService().searchByLocation(location).stream().map(Property::getPropertyId).toList();
    }

    private static AccountStatus statusOf(int userId) {
        return new MySqlUserDAO().findById(userId).getAccountStatus();
    }

    private static List<Integer> complaintIds(ComplaintStatus filter) throws Exception {
        return service.getComplaints(filter).stream().map(Complaint::getComplaintId).sorted().toList();
    }

    private static List<Integer> reportIds(ReportStatus filter) throws Exception {
        return service.getReports(filter).stream().map(Report::getReportId).sorted().toList();
    }

    private static String describeMissing(ReportItemType type) throws Exception {
        Report report = new Report();
        report.setReportedItemType(type);
        report.setReportedItemId(999);
        return service.describeReportedItem(report);
    }
}
