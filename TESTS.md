# Test results

Run on 28 December 2026 on the code of `main` at commit 39a5b1f plus the jar build added to `pom.xml`. No program code changed between the two.

| Part | Run | Passed | Failed |
|---|---|---|---|
| Test cases M1 to M6 | 116 | 116 | 0 |
| End-to-end scenario (Gate 3) | 1 | 1 | 0 |
| Final jar on its own | 5 checks | 5 | 0 |
| Database rule script | 24 statements | 23 as labelled | 1 differs, explained below |

## How these were run

These were scripted runs, on Linux with MySQL 8.0.46. The database was rebuilt from the three SQL files before each check program and before each screen test. The screen tests drove the real windows from `homestay-hub.jar`: they filled the fields, pressed the buttons and compared the messages with the expected text.

The "Run through" column says what was exercised:

- **Checks**: `BookingChecks` (34 passed), `PropertyChecks` (17 passed, 1 skipped) and `AdminChecks` (16 passed). They call the services and DAOs directly. The one skipped by `PropertyChecks`, M4-TC18, is a window test and was run through `DevLauncher`.
- **Screens**: the real windows.
- **Service**: the service or DAO method, called directly, for cases that have no button.
- **DevLauncher**: the window opened with `DevLauncher` as the user in the test.

## Not run

- **Second-person testing.** The project plan asks for each member's cases to be repeated by another member, with that member's name recorded. That has not happened yet. Use the sheet at the end.
- **Windows and Mac.** The jar has only been run on Linux.
- **All six laptops.** The setup check on every member's own machine has not been recorded.
- **Two guests booking at the same instant.** See "Known limits" in the README.

## End-to-end scenario (Gate 3)

Run in one go on a fresh database, starting from `Main`.

| Step | Seen | Result |
|---|---|---|
| Register a new guest and log in | "Registration successful. You can now log in.", then the guest window | PASS |
| Search "Ella" | Only Ella Gap Panoramic Bungalow | PASS |
| Book it, 2027-06-01 to 2027-06-04, 2 guests | Booking 7 confirmed, 3 nights at LKR 8,500.00, total LKR 25,500.00 | PASS |
| Saman opens Bookings and cancels it | The booking is listed, then "Booking cancelled." | PASS |
| The guest books the same dates again | Booking 8 confirmed | PASS |
| The administrator deactivates the guest | "Account deactivated."; the guest's login is refused | PASS |
| The administrator reactivates the guest | "Account reactivated."; the guest's login works | PASS |
| Kamal leaves 5 stars on booking 6 | "Thank you. Your review has been posted." | PASS |
| Iresha replies | "Response saved."; guests see the reply | PASS |
| The administrator removes the review | "Review removed."; it is gone from the property page | PASS |

## Final jar

Run with Java 17 from an empty folder holding only `homestay-hub.jar` and `db.properties`, except where stated.

| Check | Result |
|---|---|
| `mvn package` works on a fresh clone | PASS |
| `java -jar homestay-hub.jar` opens the login window | PASS |
| Booking 3 changes from confirmed to completed at start-up | PASS |
| Logging in as Nimal opens the guest window | PASS |
| Without `db.properties`, login shows a plain error message and the program stays open | PASS |

## Database rule script

`test_business_rules.sql` was written for the original schema. After `01_schema.sql` alone, all 24 labelled statements behave as labelled: 14 are refused and 10 are accepted.

After all three SQL files, the 14 are still refused and 9 of the 10 are accepted. The other one, "RULE 6 SUCCESS", books property 5, which is inactive. `02_fixes.sql` now refuses bookings on inactive properties, so this is the newer rule working. The same rule, reviewing a completed stay, passes in M5-TC02.

## Test cases

### Member 1: core, bookings and invoices

| Test | What is done | Expected | Run through | Result |
|---|---|---|---|---|
| M1-TC01 | Invoice.generateFor for 2027-06-01 to 2027-06-04 at 8,500 | 3 nights, total 25,500.00 | Checks | PASS |
| M1-TC02 | getNumberOfNights for booking 5 | 3 | Checks | PASS |
| M1-TC03 | isValidNic on 199012345678, 901234567V, 12345 | true, true, false | Checks | PASS |
| M1-TC04 | isValidPhone on 0771234567, 0112345 | true, false | Checks | PASS |
| M1-TC05 | PasswordUtil.hash("Test@123") vs MySQL SHA2('Test@123', 256) | identical strings | Checks | PASS |
| M1-TC06 | DevLauncher with no arguments; then with 1 guest <a JPanel class> | usage line printed; test frame opens with that title | Checks, DevLauncher | PASS |
| M1-TC07 | Run 01, 02, 03 on an empty server | no errors; 6 bookings, 6 properties | Checks | PASS |
| M1-TC08 | In Workbench, insert a booking for user 3 (deactivated) | F1 trigger error | Checks | PASS |
| M1-TC09 | Insert a booking for property 5, then property 6 | F1 trigger error both times | Checks | PASS |
| M1-TC10 | Insert a valid booking in Workbench, then its invoice with total_amount = 1 | F3 trigger error | Checks | PASS |
| M1-TC11 | Cancel booking 5 in Workbench with cancelled_by = 5; SELECT * FROM v_active_properties | F4 trigger error; property 6 not listed | Checks | PASS |
| M1-TC12 | hasOverlap(1, 2027-03-11, 2027-03-12); hasOverlap(1, 2027-03-13, 2027-03-15) | true; false (touching dates) | Checks | PASS |
| M1-TC13 | isBlocked(1, 2027-04-02, 2027-04-03); findByHost(4, CONFIRMED) | true; contains booking 5 with guest "Nimal Perera" | Checks | PASS |
| M1-TC14 | cancel on booking 4 (already cancelled) | false, row unchanged | Checks | PASS |
| M1-TC15 | findByBookingId(5) | 3 nights, 8,500.00, 25,500.00 | Checks | PASS |
| M1-TC16 | User 1 books property 1, 2027-06-01 to 2027-06-04, 2 guests | success; invoice total 25,500.00 | Checks | PASS |
| M1-TC17 | User 1 books property 1, 2027-03-11 to 2027-03-12 | "The property is already booked for some of these dates." | Checks | PASS |
| M1-TC18 | Property 1, 2027-04-02 to 2027-04-03 | "The host has marked some of these dates as unavailable." | Checks | PASS |
| M1-TC19 | Property 2 with 3 guests | "This property allows a maximum of 2 guests." | Checks | PASS |
| M1-TC20 | Check-out before check-in; check-in yesterday | the step 4 and step 3 messages | Checks | PASS |
| M1-TC21 | Property 5; property 6 | "This property is not available for booking." both times | Checks | PASS |
| M1-TC22 | User 4 (host) calls createBooking | "You do not have permission to do this." | Checks | PASS |
| M1-TC23 | After TC16, count confirmed bookings with no invoice | 0 | Checks | PASS |
| M1-TC24 | User 1 cancels the TC16 booking with a reason; then user 2 books the same dates | cancelled; user 2 succeeds | Checks | PASS |
| M1-TC25 | User 2 cancels booking 5 | "You can only cancel your own bookings." | Checks | PASS |
| M1-TC26 | User 1 cancels booking 1 (completed); user 1 books today to tomorrow, then cancels it | "Only confirmed bookings can be cancelled."; "Bookings can only be cancelled before the check-in date." | Checks | PASS |
| M1-TC27 | User 1 cancels booking 5 with an empty reason | "Please enter a reason for cancelling." | Checks | PASS |
| M1-TC28 | User 5 (host Iresha) cancels booking 5 | "You can only cancel bookings for your own properties." | Checks | PASS |
| M1-TC29 | User 4 (host Saman) cancels booking 5 | status cancelled; dates bookable again | Checks | PASS |
| M1-TC30 | User 1 getMyBookingHistory | bookings 1, 4, 5 in that order | Checks | PASS |
| M1-TC31 | User 4 getHostUpcomingBookings | booking 5 with Nimal Perera, 0771234567, dates, 2 guests | Checks | PASS |
| M1-TC32 | User 4 and user 5 getHostCompletedBookings | user 4: bookings 1, 2; user 5: bookings 3, 6 | Checks | PASS |
| M1-TC33 | User 2 getInvoice(5); user 1 getInvoice(5) | "You do not have access to this booking."; invoice 25,500.00 | Checks | PASS |
| M1-TC34 | Booking 3 status before and after starting Main | confirmed, then completed | Checks, jar start | PASS |

### Member 2: login, registration and profile

| Test | What is done | Expected | Run through | Result |
|---|---|---|---|---|
| M2-TC01 | findById(1), findById(4), findById(8) | a Guest, a Host with NIC 198812345681, an Administrator | Service | PASS |
| M2-TC02 | findAllGuestsAndHosts() | 7 users; user 8 (admin) not included | Service | PASS |
| M2-TC03 | updateStatus(2, DEACTIVATED) then back to ACTIVE | row changes both times; returns true | Service | PASS |
| M2-TC04 | Login nimal.perera@gmail.com / Test@123 | GuestHomeFrame opens | Screens | PASS |
| M2-TC05 | Login with NIMAL.PERERA@gmail.com  (capitals, trailing space) / Test@123 | succeeds | Screens | PASS |
| M2-TC06 | Login with wrong password; with unknown email; with empty fields | "Invalid email or password." twice; "Please enter your email and password." | Screens | PASS |
| M2-TC07 | Login tharindu.fernando@gmail.com (deactivated); login admin@homestayhub.lk | deactivated message; AdminHomeFrame opens | Screens | PASS |
| M2-TC08 | Guest registration with the Nationality field empty | "Please fill in all required fields." | Screens | PASS |
| M2-TC09 | Guest registration with email abc@ | "Please enter a valid email address." | Screens | PASS |
| M2-TC10 | Guest registration with email kamal.silva@gmail.com | "This email is already registered." | Screens | PASS |
| M2-TC11 | Guest registration, password abc / confirm abc; then abcdef / abcdeg | "Password must be at least 6 characters."; "Passwords do not match." | Screens | PASS |
| M2-TC12 | Valid guest registration, then login with the new account | success message; login opens GuestHomeFrame; DB row has a 64-character hash, not the password | Screens | PASS |
| M2-TC13 | Host registration with NIC 12345 | "Please enter a valid NIC (9 digits with V or X, or 12 digits)." | Screens | PASS |
| M2-TC14 | Host registration with phone 0112345678 | "Phone number must be 10 digits starting with 07." | Screens | PASS |
| M2-TC15 | Host registration with NIC 198812345681 (Saman's) | "This NIC is already registered." | Screens | PASS |
| M2-TC16 | Valid host registration with NIC 951234567V | success; DB row has role host, NIC 951234567V, nationality NULL | Screens | PASS |
| M2-TC17 | As user 1, clear Full name and save | "Please fill in all required fields." | Screens | PASS |
| M2-TC18 | As user 1, change email to kamal.silva@gmail.com | "This email is already registered." | Screens | PASS |
| M2-TC19 | As user 1, change phone to 0779999999, log out, log in | "Profile updated."; new phone shown after login | Screens | PASS |
| M2-TC20 | Click Logout in any home frame | LoginFrame opens; home frame closes; Session.getCurrentUser() is null | Screens | PASS |

### Member 3: guest screens

| Test | What is done | Expected | Run through | Result |
|---|---|---|---|---|
| M3-TC01 | Search "Ella" | Only "Ella Gap Panoramic Bungalow" (property 6's host is deactivated) | Screens | PASS |
| M3-TC02 | Search "galle"; then "Nuwara" | Galle Heritage Colonial Villa; then the no-results label (property 5 is inactive) | Screens | PASS |
| M3-TC03 | Search with an empty box | "Please enter a location to search." | Screens | PASS |
| M3-TC04 | Details of property 1 | LKR 8,500.00, max 4, host Saman Perera; Free Breakfast, Free Wi-Fi, Hot Water, Mountain View; 2 photo placeholders with URLs; unavailable 2027-03-10 to 2027-03-13 (Booked) and 2027-04-01 to 2027-04-05 (Renovation); review 1 with its host response | Screens | PASS |
| M3-TC05 | Book property 1, 2027-06-01 to 2027-06-04, 2 guests | "Booking confirmed..."; invoice shows 3 nights, LKR 8,500.00, total LKR 25,500.00 | Screens | PASS |
| M3-TC06 | Book property 1, 2027-03-11 to 2027-03-12; then 2027-04-02 to 2027-04-03 | overlap message; blocked-dates message | Screens | PASS |
| M3-TC07 | Book property 2 with 3 guests | "This property allows a maximum of 2 guests." | Screens | PASS |
| M3-TC08 | Check-in 06/01/2027; then check-out before check-in | "Please enter dates as yyyy-MM-dd."; "Check-out date must be after check-in date." | Screens | PASS |
| M3-TC09 | Open My Bookings | bookings 1, 4, 5 in that order with Completed, Cancelled, Confirmed | Screens | PASS |
| M3-TC10 | Cancel booking 5 with reason "Plans changed" | "Booking cancelled."; status Cancelled; property 1 details no longer list 2027-03-10 to 2027-03-13 | Screens | PASS |
| M3-TC11 | Select booking 1 (Completed) | Cancel button disabled | Screens | PASS |
| M3-TC12 | Cancel booking 5 and leave the reason empty | "Please enter a reason for cancelling." | Screens | PASS |
| M3-TC13 | View invoice for booking 1; for booking 4 | 3 nights, LKR 8,500.00, LKR 25,500.00; "No invoice was found for this booking." | Screens | PASS |
| M3-TC14 | As Kamal (user 2): select booking 6; select booking 2 | Leave review enabled and opens ReviewDialog; disabled for booking 2 (already reviewed) | Screens | PASS |
| M3-TC15 | Report listing on property 1 | Member 5's ReportDialog opens for property 1 | Screens | PASS |
| M3-TC16 | Logout; then DevLauncher 4 host lk.homestay.ui.GuestHomeFrame | Login window returns; guest frame refuses to open with "You do not have permission to do this." | Screens, DevLauncher | PASS |

### Member 4: host and property

| Test | What is done | Expected | Run through | Result |
|---|---|---|---|---|
| M4-TC01 | findById(1) | 4 facilities, 2 photos (cover first), host name "Saman Perera" | Checks | PASS |
| M4-TC02 | searchActiveByLocation("Ella"); findAllActiveWithHost() | property 1 only; properties 1, 2, 3, 4 and 6 with host names (all active listings, whatever the host's status; not 5) | Checks | PASS |
| M4-TC03 | Add property with Location empty | "Property name and location are required." | Checks, screens | PASS |
| M4-TC04 | Add "Hikkaduwa Beach House", Hikkaduwa, +94770000000, LKR 12,000, max 4, Free Wi-Fi and Sea View, one photo path | "Property saved."; listed as Active; a guest search for "Hikka" finds it | Checks, screens | PASS |
| M4-TC05 | Add with price 0; with price abc | "Price must be greater than zero."; "Please enter a valid price." | Checks, screens | PASS |
| M4-TC06 | Edit property 1's description | a guest sees the new text in property details at once | Checks, screens | PASS |
| M4-TC07 | Edit property 1's maximum guests to 1 | "Maximum guests cannot be lower than an existing confirmed booking (2 guests)." | Checks, screens | PASS |
| M4-TC08 | Change property 1's price to 9000 | "Price updated."; guest search shows LKR 9,000.00; booking 5's invoice still shows LKR 25,500.00 | Checks, screens | PASS |
| M4-TC09 | Block property 2, 2027-05-01 to 2027-05-03, "Family visit" | "Dates blocked."; a guest booking those dates gets the blocked-dates message | Checks, screens | PASS |
| M4-TC10 | Block property 1, 2027-03-11 to 2027-03-12; then end before start; then a start date of yesterday | "These dates overlap a confirmed booking."; "End date must be after start date."; "Blocked dates cannot start in the past." | Checks, screens | PASS |
| M4-TC11 | Remove property 1's 2027-04-01 to 2027-04-05 period | "Dates released."; a guest can now book 2027-04-02 to 2027-04-03 | Checks, screens | PASS |
| M4-TC12 | As Iresha (user 5), call deactivateProperty(1) | "You can only manage your own properties." | Checks | PASS |
| M4-TC13 | Deactivate property 2, choose No; then choose Yes | No: unchanged. Yes: "Property deactivated.", status Inactive, guest search "Galle" finds nothing | Checks, screens | PASS |
| M4-TC14 | Bookings tab, Upcoming; then Completed | booking 5: Nimal Perera, 0771234567, 2027-03-10, 2027-03-13, 2 guests; Completed: bookings 1 and 2 | Checks, screens | PASS |
| M4-TC15 | Cancel booking 5 with reason "Maintenance" | "Booking cancelled."; it leaves Upcoming; the dates are bookable again | Checks, screens | PASS |
| M4-TC16 | As Iresha: Upcoming; Completed | "No upcoming bookings."; bookings 3 and 6 | Checks, screens | PASS |
| M4-TC17 | As Kavindu (user 7), My Properties | "You have no properties yet." | Checks, screens | PASS |
| M4-TC18 | DevLauncher 1 guest lk.homestay.ui.HostHomeFrame | "You do not have permission to do this." and no window | DevLauncher | PASS |

### Member 5: reviews, complaints and reports

| Test | What is done | Expected | Run through | Result |
|---|---|---|---|---|
| M5-TC01 | findVisibleByProperty(1); findVisibleByHost(5); ComplaintDAO.findByStatus(OPEN); ReportDAO.findByStatus(PENDING) | review 1; empty; complaints 1 and 2; reports 1 and 2 | Service | PASS |
| M5-TC02 | Kamal reviews booking 6: rating 5, "Lovely lake view." | "Thank you. Your review has been posted."; it shows on property 4's details | Screens | PASS |
| M5-TC03 | Submit with no rating chosen; then with an empty comment | "Rating must be between 1 and 5."; "Please write a comment." | Screens | PASS |
| M5-TC04 | Kamal calls leaveReview on booking 2; canReview(2) | "You have already reviewed this booking."; false | Service | PASS |
| M5-TC05 | Nimal calls leaveReview on booking 5; on booking 6 | "You can only review a stay after it is completed."; "You can only review your own bookings." | Service | PASS |
| M5-TC06 | Saman responds to review 2 with "Thank you, Kamal!" | "Response saved."; the response shows under review 2 on property 2's details | Screens | PASS |
| M5-TC07 | Iresha calls respondToReview(2, ...); Saman saves an empty response | "You can only respond to reviews of your own properties."; "Please write a response." | Screens and service | PASS |
| M5-TC08 | After TC02, Iresha opens her Reviews tab | Kamal's new review on Kandy Lake Breeze Homestay, Responded = No | Screens | PASS |
| M5-TC09 | Nimal submits a complaint with no category; with no description; then "Booking Issue" with a description | "Please choose a category."; "Please describe the problem."; "Complaint submitted." and an Open row | Screens | PASS |
| M5-TC10 | Nimal reports property 1 with "Wrong photos" | "Report sent. An administrator will review it."; a pending property report for id 1 in the DB | Screens | PASS |
| M5-TC11 | Report with an empty reason; submitReport(PROPERTY, 999, "x"); Nimal submitReport(USER, 1, "x") | "Please give a reason for the report."; "The reported item does not exist."; "You cannot report yourself." | Screens and service | PASS |
| M5-TC12 | Click Report on review 1 in property 1's details | ReportDialog shows "Reporting: Review #1" | Screens | PASS |
| M5-TC13 | Set review 1 hidden (UPDATE reviews SET visibility_status = 'hidden' WHERE review_id = 1, or Member 6's screen); Saman then calls respondToReview(1, "x") | review 1 gone from property 1's details and Saman's tab; "This review has been removed." | Screens and service | PASS |
| M5-TC14 | Kamal opens Complaints | complaints 1 and 3 (newest first); complaint 3 shows "Full refund issued to guest account." | Screens | PASS |

### Member 6: administrator

| Test | What is done | Expected | Run through | Result |
|---|---|---|---|---|
| M6-TC01 | Admin login; then DevLauncher 1 guest lk.homestay.ui.AdminHomeFrame | AdminHomeFrame opens; then "You do not have permission to do this." and no window | Checks, screens, DevLauncher | PASS |
| M6-TC02 | Users tab | 7 rows (users 1 to 7) with ID, role and status; user 8 not listed | Checks, screens | PASS |
| M6-TC03 | Deactivate Kamal (user 2), confirm; then log in as Kamal | "Account deactivated."; status Deactivated; Kamal sees the deactivated message | Checks, screens | PASS |
| M6-TC04 | deactivateUser(8); deactivate Tharindu (user 3) | "Administrator accounts cannot be deactivated."; "This account is already deactivated." | Checks | PASS |
| M6-TC05 | Reactivate Nimal (active); reactivate Tharindu, then log in as Tharindu | "Only deactivated accounts can be reactivated."; "Account reactivated." and the login works | Checks, screens | PASS |
| M6-TC06 | Deactivate Saman (host 4); a guest searches "Ella"; reactivate Saman | no results (property 1 hidden); after reactivation property 1 is back | Checks, screens | PASS |
| M6-TC07 | Listings tab; View details on property 1 | properties 1, 2, 3, 4, 6 with host name and phone; details show description, contact and 4 facilities | Checks, screens | PASS |
| M6-TC08 | Remove listing 2, confirm; a guest searches "Galle" | "Listing removed."; no results; property 1 unchanged | Checks, screens | PASS |
| M6-TC09 | Reviews tab: remove review 1; then try again | "Review removed.", Hidden; not on property 1's details or in Saman's Reviews tab; then "This review has already been removed." | Checks, screens | PASS |
| M6-TC10 | Complaints: All, then Open, then Resolved | 3 rows with complainant, category and date; Open: 1 and 2; Resolved: 3 | Checks, screens | PASS |
| M6-TC11 | Resolve complaint 1 with empty details; with "Host refunded the cleaning fee."; then resolve complaint 3 | "Please enter the resolution details."; "Complaint resolved." with today's date; "Only open complaints can be resolved." | Checks, screens | PASS |
| M6-TC12 | Reports, Pending; select report 1; Mark as reviewed | reports 1 and 2; "Property #1: Ella Gap Panoramic Bungalow (host Saman Perera, active)" and its reason; it moves to Reviewed | Checks, screens | PASS |
| M6-TC13 | Select report 2 (user 3), click Deactivate user | "This account is already deactivated." | Checks, screens | PASS |
| M6-TC14 | Mark report 3 as reviewed (markReportReviewed(3)) | "This report has already been reviewed." | Checks | PASS |

## Second-person testing

Fill in one row for each module when another member has repeated its cases on a freshly reset database.

| Module | Tested by | Date | Cases passed | Notes |
|---|---|---|---|---|
| Member 1 | | | | |
| Member 2 | | | | |
| Member 3 | | | | |
| Member 4 | | | | |
| Member 5 | | | | |
| Member 6 | | | | |
