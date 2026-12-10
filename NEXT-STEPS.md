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

## Next
1. dao/impl/MySqlBookingDAO, MySqlInvoiceDAO
2. service/BookingService (Member 1 doc sections 9-11, exact messages)
3. Main, DevLauncher, README.md, TESTS.md, src/test/.../BookingChecks.java
4. Compile with Maven and run BookingChecks against MySQL
