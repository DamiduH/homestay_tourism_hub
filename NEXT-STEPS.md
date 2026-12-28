# Member 1 progress

## Done: core (compiles on Java 17)
- pom.xml (Java 17, mysql-connector-j only), .gitignore, db.properties.example
- 8 enums with toDb()/fromDb() (master 4.1)
- 13 models incl. Booking.getNumberOfNights(), Invoice.generateFor/calculate* , Review.isValidRating (master 4.2)
- Utilities: DBConnection, Session, Validator, PasswordUtil, ValidationException, DataAccessException, UiUtil (master 4.3)
- All 7 DAO interfaces, exact signatures (master 4.4)
- sql/01_schema.sql = databse.sql unchanged

## Done: SQL
- sql/02_fixes.sql: F1-F6 (new booking insert/update triggers, invoice trigger, fixed v_active_properties, event scheduler on)
- sql/03_test_data.sql: passwords Test@123, property 6, bookings 5-6 with invoices, blocked period
- Tested on MySQL 8.0.46: scripts run clean, 6 properties / 6 bookings / 5 invoices; TC07-TC11 trigger checks pass

## Done: booking and invoice
- dao/impl/MySqlBookingDAO, MySqlInvoiceDAO
- service/BookingService: createBooking (booking + invoice in one transaction), cancelAsGuest, cancelAsHost,
  getBooking, getInvoice, getMyBookingHistory, getHostUpcomingBookings, getHostCompletedBookings,
  getConfirmedBookings, completePastBookings
- Main (completes past bookings, then opens LoginFrame), DevLauncher (userId role ClassName)
- PropertyService() now uses MySqlBookingDAO; HostBookingsPanel calls BookingService directly
- src/test/java/lk/homestay/BookingChecks.java: M1-TC01 to TC34 pass on MySQL 8 (fresh 01/02/03 reset)
- PropertyChecks: 17 pass, TC18 is a hand check through DevLauncher

## How to run the checks
1. Reset the database: run sql/01_schema.sql, 02_fixes.sql, 03_test_data.sql in that order.
2. mvn test-compile
3. Run lk.homestay.BookingChecks (or PropertyChecks) from the IDE, with db.properties in the project folder.
   Reset the database again before each run, because the checks add and cancel bookings.

## Done: admin and login routing
- service/AdminService, ui/AdminHomeFrame and its 5 panels in ui/admin (US21 to US30)
- LoginFrame opens GuestHomeFrame, HostHomeFrame or AdminHomeFrame by role
- src/test/java/lk/homestay/AdminChecks.java: M6-TC01 to TC14 at service level (run like BookingChecks)

## Done: README, tests and jar
- README.md (setup, build, sample accounts, known limits) and TESTS.md (116 cases, Gate 3, jar checks)
- mvn package builds target/homestay-hub.jar with the MySQL driver inside

## Next
1. Each member's cases repeated by another member, names recorded at the end of TESTS.md
2. Run the jar on Windows and on every member's laptop
