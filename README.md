# Local Homestay & Tourism Hub

Group 11, Object-Oriented Programming and Database project.

A Java Swing desktop program, backed by a MySQL database, for finding and booking homestays in Sri Lanka. It has three kinds of user:

- **Guest**: registers, searches by location, books a stay, sees the invoice, cancels, leaves a review.
- **Host**: registers, lists properties, sets prices and blocked dates, sees and cancels bookings, replies to reviews.
- **Administrator**: manages accounts, listings, reviews, complaints and reports.

Bookings are confirmed at once, with no host approval, and an invoice is made with each booking. Online payment, notifications, disputes, announcements and downloadable reports are outside the scope.

## What you need

| | Version |
|---|---|
| Java | 17 or later |
| MySQL Server | 8.0.16 or later (older versions ignore the CHECK rules) |
| Maven | 3.8 or later, only to build from source |

## Set up the database

Run these three files in this order, as `root`, on a server that has no `homestay_tourism_hub` database yet.

1. `sql/01_schema.sql`: tables, triggers, views and sample rows
2. `sql/02_fixes.sql`: extra booking and invoice rules, and the daily event
3. `sql/03_test_data.sql`: test passwords and extra sample rows

In MySQL Workbench, open each file and press the lightning button. From a terminal in the project folder (Command Prompt, not PowerShell, on Windows):

```
mysql -u root -p < sql/01_schema.sql
mysql -u root -p < sql/02_fixes.sql
mysql -u root -p < sql/03_test_data.sql
```

You should end up with 6 properties, 6 bookings and 5 invoices.

**To reset** before a demo or a test run, first run `DROP DATABASE homestay_tourism_hub;` (this deletes everything in it), then the three files again.

## Connect the program to your database

Copy `db.properties.example` to a new file named `db.properties` in the same folder, and put your own MySQL password in it. Git ignores `db.properties`, so your password is not uploaded.

## Build and run

```
mvn package
java -jar target/homestay-hub.jar
```

Run it from the project folder. To run it somewhere else, put `homestay-hub.jar` and `db.properties` in one folder and start it from there. The MySQL driver is inside the jar.

In NetBeans or VS Code you can run `lk.homestay.Main` instead.

## Sample accounts

Every sample account has the password `Test@123`.

| Role | Name | Email |
|---|---|---|
| Guest | Nimal Perera | nimal.perera@gmail.com |
| Guest | Kamal Silva | kamal.silva@gmail.com |
| Guest, deactivated | Tharindu Fernando | tharindu.fernando@gmail.com |
| Host | Saman Perera | saman.perera@gmail.com |
| Host | Iresha Silva | iresha.silva@gmail.com |
| Host, no properties | Kavindu Perera | kavindu.perera@gmail.com |
| Host, deactivated | Amal Fernando | amal.fernando@gmail.com |
| Administrator | System Administrator | admin@homestayhub.lk |

Guests and hosts can also register from the login window. Administrators cannot.

## How the code is organised

Each layer only calls the one below it.

| Layer | Package | Job |
|---|---|---|
| Screens | `lk.homestay.ui` | Windows, tabs and dialogs |
| Services | `lk.homestay.service` | Business rules and permission checks |
| Data access | `lk.homestay.dao`, `lk.homestay.dao.impl` | SQL, behind interfaces |
| Database | `sql/` | Tables, constraints, triggers, views |

`lk.homestay.model` holds the classes and enums. `Guest`, `Host` and `Administrator` extend `User`. `lk.homestay.util` holds validation, password hashing and the logged-in session.

| Module | Main classes |
|---|---|
| Core, bookings and invoices | `BookingService`, `MySqlBookingDAO`, `MySqlInvoiceDAO` |
| Login, registration and profile | `AuthService`, `MySqlUserDAO`, `LoginFrame`, `ui.auth` |
| Guest screens | `GuestHomeFrame`, `ui.guest` |
| Host and property | `PropertyService`, `MySqlPropertyDAO`, `HostHomeFrame`, `ui.host` |
| Reviews, complaints and reports | `ReviewService`, `ComplaintService`, `ReportService`, `ui.feedback` |
| Administrator | `AdminService`, `AdminHomeFrame`, `ui.admin` |

## Tests

Results are in [TESTS.md](TESTS.md). To run the check programs, reset the database before each one, because they add and cancel bookings.

```
mvn package
java -cp "target/homestay-hub.jar;target/test-classes" lk.homestay.BookingChecks
java -cp "target/homestay-hub.jar;target/test-classes" lk.homestay.PropertyChecks
java -cp "target/homestay-hub.jar;target/test-classes" lk.homestay.AdminChecks
```

On Mac or Linux, use `:` instead of `;`.

To open one screen without logging in, use `DevLauncher` with a user id, a role and a class name:

```
java -cp target/homestay-hub.jar lk.homestay.DevLauncher 1 guest lk.homestay.ui.guest.SearchPanel
```

## Known limits

- The booking window allows at most 20 guests, although a host can list a property for up to 50.
- A deactivated listing cannot be switched back on from the program.
- A booking can only be cancelled before its check-in date, so one made for today cannot be cancelled.
- If a host removes the cover photo while editing, the next existing photo is not saved as the new cover.
- The sample photo links do not exist, so the program shows "Photo not available" for them.
- Passwords are stored as plain SHA-256. A real product would use a slower method such as bcrypt.
- Two guests confirming the same dates at almost the same instant could both succeed, because the property is not locked during the check.

## If something goes wrong

| What you see | What to check |
|---|---|
| "A database error occurred. Please try again." when you log in | MySQL is running, `db.properties` is in the folder you started from, and its password is right |
| `Table ... already exists` when you run `01_schema.sql` | Drop the database first (see "To reset") |
| `02_fixes.sql` fails on its last line | Run it as `root`; turning on the event scheduler needs an administrator account |
| "Invalid email or password." for a sample account | `03_test_data.sql` has not been run |
