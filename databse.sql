
-- final_database.sql
-- Local Homestay & Tourism Hub — Integrated Database
-- Owner: Damidu (Architecture & Integration)
-- Target: MySQL 8.0+ (relies on CHECK constraints, triggers, EVENTS)
-- =====================================================================
--
-- ARCHITECTURE DECISIONS (apply to the whole schema, override anything
-- that conflicts in the individual module files):
--
--   1. Naming:      snake_case, plural table names, singular_id PKs
--                    (user_id, property_id, booking_id ...). FK columns
--                    reuse the referenced PK's name.
--   2. Inheritance:  Single Table Inheritance — one `users` table with
--                    a `role` column. No separate Host/Guest/Admin
--                    tables, no Account table (merged into User).
--   3. Status values: ALWAYS lowercase, ALWAYS enforced with an
--                    explicit CHECK constraint (not MySQL ENUM, so
--                    values can be extended later without ALTER TABLE
--                    rewriting the column type).
--   4. Derived data: `bookings.booking_status = 'completed'` is never
--                    set directly by application code. It is flipped
--                    automatically by a scheduled EVENT once
--                    check_out_date has passed.
--   5. Cross-table business rules that a plain FK/CHECK cannot express
--                    (role correctness, guest-capacity, double-booking,
--                    review-eligibility) are enforced with TRIGGERS,
--                    not left to the application layer.
--
-- =====================================================================


-- =====================================================================
-- 0. DATABASE
-- =====================================================================
CREATE DATABASE IF NOT EXISTS homestay_tourism_hub
    CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci; -- This just sets how the database stores and compares text.

USE homestay_tourism_hub;


-- 1. USERS  (module: Sasindu)
--    FIX: nic_number is now nullable (host-only). nationality added
--    (guest-only, was missing entirely). A CHECK enforces the right
--    field is present for the right role instead of trusting the app.
-- =====================================================================
CREATE TABLE users (
    user_id         INT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    email           VARCHAR(150) NOT NULL UNIQUE,
    password        VARCHAR(255) NOT NULL,
    phone_number    VARCHAR(15)  NOT NULL,
    nic_number      VARCHAR(20)  NULL UNIQUE,   -- required for hosts only
    nationality     VARCHAR(50)  NULL,          -- required for guests only
    role            VARCHAR(20)  NOT NULL,
    account_status  VARCHAR(20)  NOT NULL DEFAULT 'active',
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT chk_users_role
        CHECK (role IN ('guest', 'host', 'admin')),
    CONSTRAINT chk_users_account_status
        CHECK (account_status IN ('active', 'deactivated')),
    CONSTRAINT chk_users_role_fields
        CHECK (
            (role = 'host'  AND nic_number  IS NOT NULL) OR
            (role = 'guest' AND nationality IS NOT NULL) OR
            (role = 'admin')
        )
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;


-- =====================================================================
-- 2. PROPERTIES  (module: Savindu)
--    FIX: removed the stray CREATE DATABASE/USE statements that would
--    have put this table in a different database. Normalized
--    active_status to lowercase to match the project-wide convention.
-- =====================================================================
CREATE TABLE facilities (
    facility_id   INT NOT NULL AUTO_INCREMENT,
    facility_name VARCHAR(100) NOT NULL,

    PRIMARY KEY (facility_id),
    CONSTRAINT uq_facility_name UNIQUE (facility_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE properties (
    property_id         INT NOT NULL AUTO_INCREMENT,
    host_id             INT NOT NULL,
    property_name       VARCHAR(150) NOT NULL,
    location            VARCHAR(255) NOT NULL,
    description         TEXT NULL,
    contact_information VARCHAR(100) NOT NULL,
    price_per_night     DECIMAL(10, 2) NOT NULL,
    maximum_guests      INT NOT NULL,
    active_status       VARCHAR(20) NOT NULL DEFAULT 'active',
    created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (property_id),
    CONSTRAINT fk_properties_host FOREIGN KEY (host_id)
        REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_properties_price CHECK (price_per_night > 0),
    CONSTRAINT chk_properties_guest_capacity CHECK (maximum_guests > 0),
    CONSTRAINT chk_properties_status CHECK (active_status IN ('active', 'inactive')),
    INDEX idx_properties_location_status (location, active_status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE property_photos (
    photo_id    INT NOT NULL AUTO_INCREMENT,
    property_id INT NOT NULL,
    photo_url   VARCHAR(255) NOT NULL,
    is_cover    BOOLEAN NOT NULL DEFAULT FALSE,

    PRIMARY KEY (photo_id),
    CONSTRAINT fk_photos_property FOREIGN KEY (property_id)
        REFERENCES properties(property_id) ON DELETE CASCADE ON UPDATE RESTRICT,
    INDEX idx_photos_property (property_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE property_facilities (
    property_id INT NOT NULL,
    facility_id INT NOT NULL,

    PRIMARY KEY (property_id, facility_id),
    CONSTRAINT fk_prop_fac_property FOREIGN KEY (property_id)
        REFERENCES properties(property_id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_prop_fac_facility FOREIGN KEY (facility_id)
        REFERENCES facilities(facility_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;


-- =====================================================================
-- 3. BOOKINGS & AVAILABILITY  (module: Thinuga)
--    This file was already the most rigorous of the five — kept almost
--    as-is. Normalized booking_status to lowercase for consistency and
--    removed the plain ENUM in favor of CHECK (matches project
--    convention #3), everything else (cancellation-consistency CHECK,
--    indexes) is unchanged.
-- =====================================================================
CREATE TABLE bookings (
    booking_id          INT NOT NULL AUTO_INCREMENT,
    guest_id            INT NOT NULL,
    property_id         INT NOT NULL,
    check_in_date       DATE NOT NULL,
    check_out_date      DATE NOT NULL,
    number_of_guests    INT NOT NULL,
    booking_status      VARCHAR(20) NOT NULL DEFAULT 'confirmed',
    booking_date        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cancelled_at        DATETIME NULL,
    cancelled_by        INT NULL,
    cancellation_reason VARCHAR(255) NULL,

    PRIMARY KEY (booking_id),
    CONSTRAINT fk_bookings_guest FOREIGN KEY (guest_id)
        REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_bookings_property FOREIGN KEY (property_id)
        REFERENCES properties(property_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_bookings_cancelled_by FOREIGN KEY (cancelled_by)
        REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_bookings_dates CHECK (check_in_date < check_out_date),
    CONSTRAINT chk_bookings_guest_count CHECK (number_of_guests > 0),
    CONSTRAINT chk_bookings_status CHECK
        (booking_status IN ('confirmed', 'cancelled', 'completed')),
    CONSTRAINT chk_bookings_cancellation CHECK (
        (booking_status = 'cancelled'
         AND cancelled_at IS NOT NULL AND cancelled_by IS NOT NULL
         AND cancelled_at >= booking_date
         AND DATE(cancelled_at) < check_in_date)
        OR
        (booking_status <> 'cancelled'
         AND cancelled_at IS NULL AND cancelled_by IS NULL
         AND cancellation_reason IS NULL)
    ),
    INDEX idx_bookings_availability
        (property_id, booking_status, check_in_date, check_out_date),
    INDEX idx_bookings_guest_history (guest_id, check_in_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE property_unavailable_dates (
    unavailable_id INT NOT NULL AUTO_INCREMENT,
    property_id    INT NOT NULL,
    start_date     DATE NOT NULL,
    end_date       DATE NOT NULL,
    reason         VARCHAR(255) NULL,
    created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (unavailable_id),
    CONSTRAINT fk_unavailable_property FOREIGN KEY (property_id)
        REFERENCES properties(property_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_unavailable_dates CHECK (start_date < end_date),
    UNIQUE KEY uq_unavailable_exact_range (property_id, start_date, end_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;


-- =====================================================================
-- 4. INVOICES & REVIEWS  (module: Kajani)
--    FIX #1: invoices.booking_id referenced the non-existent table
--    `booking` (singular) — corrected to `bookings`.
--    FIX #2: added UNIQUE(booking_id) on invoices (one invoice per
--    booking) and on reviews (one review per booking) — their own
--    seed data had already inserted two reviews for the same booking,
--    which this constraint now prevents.
--    FIX #3: added the missing rating CHECK (1–5), an explicit
--    price/amount sanity CHECK, and normalized visibility_status.
-- =====================================================================
CREATE TABLE invoices (
    invoice_id        INT AUTO_INCREMENT PRIMARY KEY,
    booking_id        INT NOT NULL UNIQUE,
    issue_date        DATETIME DEFAULT CURRENT_TIMESTAMP,
    number_of_nights  INT NOT NULL,
    price_per_night   DECIMAL(10, 2) NOT NULL,   -- snapshot at booking time, deliberately NOT joined live to properties
    total_amount      DECIMAL(10, 2) NOT NULL,

    CONSTRAINT fk_invoices_booking FOREIGN KEY (booking_id)
        REFERENCES bookings(booking_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_invoices_nights CHECK (number_of_nights > 0),
    CONSTRAINT chk_invoices_price CHECK (price_per_night > 0),
    CONSTRAINT chk_invoices_total CHECK (total_amount > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE reviews (
    review_id          INT AUTO_INCREMENT PRIMARY KEY,
    guest_id           INT NOT NULL,
    property_id        INT NOT NULL,
    booking_id         INT NOT NULL UNIQUE,      -- one review per booking
    rating             INT NOT NULL,
    comment            TEXT,
    host_response      TEXT,
    review_date        DATETIME DEFAULT CURRENT_TIMESTAMP,
    visibility_status  VARCHAR(20) NOT NULL DEFAULT 'visible',

    CONSTRAINT fk_reviews_guest FOREIGN KEY (guest_id)
        REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_reviews_property FOREIGN KEY (property_id)
        REFERENCES properties(property_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_reviews_booking FOREIGN KEY (booking_id)
        REFERENCES bookings(booking_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_reviews_rating CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT chk_reviews_visibility CHECK (visibility_status IN ('visible', 'hidden'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;


-- =====================================================================
-- 5. COMPLAINTS & REPORTS  (module: Dinethi)
--    FIX: statuses normalized to lowercase, made CHECK-enforced
--    (previously plain VARCHAR with no constraint at all). Added an
--    all-or-nothing resolution CHECK on complaints, mirroring the
--    cancellation-consistency pattern already used in bookings.
-- =====================================================================
CREATE TABLE complaints (
    complaint_id        INT AUTO_INCREMENT PRIMARY KEY,
    submitted_by        INT NOT NULL,
    category             VARCHAR(100) NOT NULL,
    description          TEXT NOT NULL,
    submission_date      DATETIME DEFAULT CURRENT_TIMESTAMP,
    complaint_status     VARCHAR(20) NOT NULL DEFAULT 'open',
    resolution_details   TEXT NULL,
    resolution_date      DATETIME NULL,

    CONSTRAINT fk_complaints_user FOREIGN KEY (submitted_by)
        REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_complaints_status CHECK (complaint_status IN ('open', 'resolved')),
    CONSTRAINT chk_complaints_resolution CHECK (
        (complaint_status = 'resolved'
         AND resolution_details IS NOT NULL AND resolution_date IS NOT NULL)
        OR
        (complaint_status = 'open'
         AND resolution_details IS NULL AND resolution_date IS NULL)
    )
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE reports (
    report_id           INT AUTO_INCREMENT PRIMARY KEY,
    reported_by          INT NOT NULL,
    reported_item_type   VARCHAR(20) NOT NULL,
    reported_item_id     INT NOT NULL,
    reason               VARCHAR(255) NOT NULL,
    submission_date      DATETIME DEFAULT CURRENT_TIMESTAMP,
    report_status        VARCHAR(20) NOT NULL DEFAULT 'pending',

    CONSTRAINT fk_reports_user FOREIGN KEY (reported_by)
        REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_reports_item_type CHECK (reported_item_type IN ('property', 'user', 'review')),
    CONSTRAINT chk_reports_status CHECK (report_status IN ('pending', 'reviewed'))
    -- NOTE: reported_item_id cannot be a real FK since it points at one
    -- of three different tables depending on reported_item_type. That
    -- lookup must be validated in the application layer.
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;


-- =====================================================================
-- 6. TRIGGERS
--    Cross-table business rules a CHECK/FK cannot express. These were
--    explicitly deferred by the team plan until integration — this is
--    that integration.
-- =====================================================================
DELIMITER $$

-- 6.1 A property's host_id must actually belong to a 'host' user
CREATE TRIGGER trg_properties_host_role_ins BEFORE INSERT ON properties
FOR EACH ROW
BEGIN
    DECLARE v_role VARCHAR(20);
    SELECT role INTO v_role FROM users WHERE user_id = NEW.host_id;
    IF v_role IS NULL OR v_role <> 'host' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'host_id must reference a user with role = host';
    END IF;
END$$

CREATE TRIGGER trg_properties_host_role_upd BEFORE UPDATE ON properties
FOR EACH ROW
BEGIN
    DECLARE v_role VARCHAR(20);
    SELECT role INTO v_role FROM users WHERE user_id = NEW.host_id;
    IF v_role IS NULL OR v_role <> 'host' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'host_id must reference a user with role = host';
    END IF;
END$$

-- 6.2 Bookings: guest role check + guest-capacity + double-booking +
--     blocked-dates check, all on INSERT
CREATE TRIGGER trg_bookings_before_insert BEFORE INSERT ON bookings
FOR EACH ROW
BEGIN
    DECLARE v_role VARCHAR(20);
    DECLARE v_capacity INT;
    DECLARE v_conflict INT;

    SELECT role INTO v_role FROM users WHERE user_id = NEW.guest_id;
    IF v_role IS NULL OR v_role <> 'guest' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'guest_id must reference a user with role = guest';
    END IF;

    SELECT maximum_guests INTO v_capacity FROM properties WHERE property_id = NEW.property_id;
    IF v_capacity IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'property_id does not exist';
    ELSEIF NEW.number_of_guests > v_capacity THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'number_of_guests exceeds this property maximum_guests';
    END IF;

    SELECT COUNT(*) INTO v_conflict
    FROM bookings
    WHERE property_id = NEW.property_id
      AND booking_status = 'confirmed'
      AND NEW.check_in_date < check_out_date
      AND NEW.check_out_date > check_in_date;
    IF v_conflict > 0 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Property is already booked for the selected dates';
    END IF;

    SELECT COUNT(*) INTO v_conflict
    FROM property_unavailable_dates
    WHERE property_id = NEW.property_id
      AND NEW.check_in_date < end_date
      AND NEW.check_out_date > start_date;
    IF v_conflict > 0 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Property is marked unavailable for the selected dates';
    END IF;
END$$

-- 6.3 Same overlap protection when a booking's dates are edited
CREATE TRIGGER trg_bookings_before_update BEFORE UPDATE ON bookings
FOR EACH ROW
BEGIN
    DECLARE v_conflict INT;
    IF NEW.booking_status = 'confirmed'
       AND (NEW.check_in_date <> OLD.check_in_date OR NEW.check_out_date <> OLD.check_out_date OR NEW.property_id <> OLD.property_id) THEN

        SELECT COUNT(*) INTO v_conflict
        FROM bookings
        WHERE property_id = NEW.property_id
          AND booking_status = 'confirmed'
          AND booking_id <> NEW.booking_id
          AND NEW.check_in_date < check_out_date
          AND NEW.check_out_date > check_in_date;
        IF v_conflict > 0 THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'Property is already booked for the selected dates';
        END IF;
    END IF;
END$$

-- 6.4 A host cannot block dates that overlap an existing confirmed booking
CREATE TRIGGER trg_unavailable_before_insert BEFORE INSERT ON property_unavailable_dates
FOR EACH ROW
BEGIN
    DECLARE v_conflict INT;
    SELECT COUNT(*) INTO v_conflict
    FROM bookings
    WHERE property_id = NEW.property_id
      AND booking_status = 'confirmed'
      AND NEW.start_date < check_out_date
      AND NEW.end_date > check_in_date;
    IF v_conflict > 0 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Cannot block dates that overlap an existing confirmed booking';
    END IF;
END$$

-- 6.5 Reviews only allowed for the guest/property's own completed booking
CREATE TRIGGER trg_reviews_before_insert BEFORE INSERT ON reviews
FOR EACH ROW
BEGIN
    DECLARE v_status VARCHAR(20);
    DECLARE v_guest INT;
    DECLARE v_property INT;

    SELECT booking_status, guest_id, property_id
      INTO v_status, v_guest, v_property
      FROM bookings WHERE booking_id = NEW.booking_id;

    IF v_status IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Referenced booking does not exist';
    ELSEIF v_status <> 'completed' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Reviews can only be left for completed bookings';
    ELSEIF v_guest <> NEW.guest_id OR v_property <> NEW.property_id THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'guest_id/property_id do not match the referenced booking';
    END IF;
END$$

DELIMITER ;


-- =====================================================================
-- 7. SCHEDULED EVENT — derive 'completed' status automatically
--    Requires: SET GLOBAL event_scheduler = ON;  (run once, needs
--    SUPER/SYSTEM_VARIABLES_ADMIN privilege — not included here since
--    it's a server setting, not part of the schema)
-- =====================================================================
DELIMITER $$
CREATE EVENT IF NOT EXISTS ev_complete_past_bookings
ON SCHEDULE EVERY 1 DAY
DO
BEGIN
    UPDATE bookings
    SET booking_status = 'completed'
    WHERE booking_status = 'confirmed'
      AND check_out_date < CURDATE();
END$$
DELIMITER ;


-- =====================================================================
-- 8. VIEWS
-- =====================================================================
CREATE VIEW v_active_properties AS
SELECT p.property_id, p.property_name, p.location, p.price_per_night,
       p.maximum_guests, u.name AS host_name, u.phone_number AS host_contact
FROM properties p
JOIN users u ON p.host_id = u.user_id
WHERE p.active_status = 'active';

CREATE VIEW v_pending_complaints AS
SELECT c.complaint_id, u.name AS submitted_by_user, u.email AS user_email,
       c.category, c.description, c.submission_date
FROM complaints c
JOIN users u ON c.submitted_by = u.user_id
WHERE c.complaint_status = 'open'
ORDER BY c.submission_date ASC;

CREATE VIEW v_visible_reviews AS
SELECT r.review_id, r.property_id, r.rating, r.comment, r.host_response, r.review_date
FROM reviews r
WHERE r.visibility_status = 'visible';


-- =====================================================================
-- 9. SEED DATA
--    Merged from all five modules. Fixed to reference each other
--    correctly, de-duplicated (the original review insert for
--    booking_id=1 appeared twice), and cast to the lowercase status
--    convention throughout. Two bookings are seeded as already
--    'completed' (past dates) specifically so the review examples
--    below satisfy trg_reviews_before_insert.
-- =====================================================================

-- 9.1 Users
INSERT INTO users (name, email, password, phone_number, nic_number, nationality, role, account_status) VALUES
('Nimal Perera',        'nimal.perera@gmail.com',       'hashed_pw_001', '0771234567', NULL,           'Sri Lankan', 'guest', 'active'),
('Kamal Silva',         'kamal.silva@gmail.com',        'hashed_pw_002', '0712345678', NULL,           'Sri Lankan', 'guest', 'active'),
('Tharindu Fernando',   'tharindu.fernando@gmail.com',  'hashed_pw_003', '0753456789', NULL,           'British',    'guest', 'deactivated'),
('Saman Perera',        'saman.perera@gmail.com',       'hashed_pw_004', '0764567890', '198812345681', NULL,         'host',  'active'),
('Iresha Silva',        'iresha.silva@gmail.com',       'hashed_pw_005', '0725678901', '199212345682', NULL,         'host',  'active'),
('Amal Fernando',       'amal.fernando@gmail.com',      'hashed_pw_006', '0786789012', '198912345683', NULL,         'host',  'deactivated'),
('Kavindu Perera',      'kavindu.perera@gmail.com',     'hashed_pw_007', '0707890123', '200212345684', NULL,         'host',  'active'),
('System Administrator','admin@homestayhub.lk',         'hashed_pw_008', '0112345678', NULL,           NULL,         'admin', 'active');
-- user_id: 1=Nimal(guest) 2=Kamal(guest) 3=Tharindu(guest) 4=Saman(host)
--          5=Iresha(host) 6=Amal(host) 7=Kavindu(host) 8=Admin

-- 9.2 Facilities
INSERT INTO facilities (facility_name) VALUES
('Free Wi-Fi'), ('Air Conditioning'), ('Hot Water'), ('Free Breakfast'),
('Swimming Pool'), ('Kitchen Access'), ('Private Parking'), ('Washing Machine'),
('Sea View'), ('Mountain View');

-- 9.3 Properties (host_id now points at real hosts: 4=Saman, 5=Iresha)
INSERT INTO properties (host_id, property_name, location, description, contact_information, price_per_night, maximum_guests, active_status) VALUES
(4, 'Ella Gap Panoramic Bungalow',   'Ella',         'Peaceful mountain chalet with direct panoramic views of Ella Rock and lush tea estates.',              '+94771122334', 8500.00,  4, 'active'),
(4, 'Galle Heritage Colonial Villa', 'Galle',        'Authentic Dutch colonial-era retreat within walking distance of the historic Galle Fort ramparts.',    '+94772233445', 15000.00, 2, 'active'),
(5, 'Mirissa Sunset Surf Cottage',   'Mirissa',      'Cozy beachfront lodging offering direct beach access, whale watching tours, and fresh coastal breezes.', '+94773344556', 11500.00, 6, 'active'),
(5, 'Kandy Lake Breeze Homestay',    'Kandy',        'Serene lakeside accommodation in the historic city of Kandy, close to cultural landmarks.',              '+94774455667', 6800.00,  3, 'active'),
(4, 'Nuwara Eliya Misty Pines Cabin','Nuwara Eliya', 'Warm wooden cabin with a traditional hearth, nestled amid scenic pine gardens and cold climate hills.',  '+94775566778', 9500.00,  5, 'inactive');
-- property_id: 1=Ella 2=Galle 3=Mirissa 4=Kandy 5=Nuwara Eliya

-- 9.4 Property photos
INSERT INTO property_photos (property_id, photo_url, is_cover) VALUES
(1, 'https://storage.tourismhub.lk/props/p1_cover.jpg', TRUE),
(1, 'https://storage.tourismhub.lk/props/p1_balcony.jpg', FALSE),
(2, 'https://storage.tourismhub.lk/props/p2_cover.jpg', TRUE),
(2, 'https://storage.tourismhub.lk/props/p2_courtyard.jpg', FALSE),
(3, 'https://storage.tourismhub.lk/props/p3_cover.jpg', TRUE),
(3, 'https://storage.tourismhub.lk/props/p3_bedroom.jpg', FALSE),
(4, 'https://storage.tourismhub.lk/props/p4_cover.jpg', TRUE),
(4, 'https://storage.tourismhub.lk/props/p4_verandah.jpg', FALSE),
(5, 'https://storage.tourismhub.lk/props/p5_cover.jpg', TRUE),
(5, 'https://storage.tourismhub.lk/props/p5_fireplace.jpg', FALSE);

-- 9.5 Property <-> Facility links
INSERT INTO property_facilities (property_id, facility_id) VALUES
(1,1),(1,3),(1,4),(1,10),
(2,1),(2,2),(2,3),(2,7),
(3,1),(3,2),(3,3),(3,4),(3,9),
(4,1),(4,3),(4,7),
(5,3),(5,6),(5,7),(5,10);

-- 9.6 Bookings
-- Two are pre-dated and inserted directly as 'completed' so the review
-- seed data below satisfies trg_reviews_before_insert. One is a normal
-- future 'confirmed' booking. One demonstrates a valid cancellation.
INSERT INTO bookings (guest_id, property_id, check_in_date, check_out_date, number_of_guests, booking_status, booking_date) VALUES
(1, 1, '2026-06-01', '2026-06-04', 3, 'completed', '2026-05-20 10:00:00'),
(2, 2, '2026-07-10', '2026-07-12', 2, 'completed', '2026-06-28 09:15:00'),
(3, 3, '2026-09-20', '2026-09-24', 4, 'confirmed', '2026-09-05 11:30:00');

INSERT INTO bookings (guest_id, property_id, check_in_date, check_out_date, number_of_guests, booking_status, booking_date, cancelled_at, cancelled_by, cancellation_reason) VALUES
(1, 4, '2026-10-15', '2026-10-18', 2, 'cancelled', '2026-09-01 08:00:00', '2026-09-10 12:00:00', 1, 'Change of travel plans');
-- booking_id: 1=Nimal@Ella(completed) 2=Kamal@Galle(completed) 3=Tharindu@Mirissa(confirmed) 4=Nimal@Kandy(cancelled)

-- 9.7 Property unavailable dates (host-blocked, no overlapping bookings)
INSERT INTO property_unavailable_dates (property_id, start_date, end_date, reason) VALUES
(5, '2026-11-01', '2026-11-15', 'Host renovation');

-- 9.8 Invoices — generated at confirmation, one per non-cancelled booking
INSERT INTO invoices (booking_id, number_of_nights, price_per_night, total_amount) VALUES
(1, 3, 8500.00,  25500.00),
(2, 2, 15000.00, 30000.00),
(3, 4, 11500.00, 46000.00);

-- 9.9 Reviews — only for completed bookings (1 and 2), one each
INSERT INTO reviews (guest_id, property_id, booking_id, rating, comment, host_response) VALUES
(1, 1, 1, 5, 'Very good property and friendly host.', 'Thank you for your review!'),
(2, 2, 2, 4, 'Good location and comfortable rooms.', NULL);

-- 9.10 Complaints
INSERT INTO complaints (submitted_by, category, description, submission_date, complaint_status, resolution_details, resolution_date) VALUES
(2, 'Property Condition',   'The property was not clean upon check-in and AC was not working.', '2026-08-10 10:30:00', 'open',     NULL,                                      NULL),
(3, 'Host Behavior',        'Host was rude and asked for extra payments outside the app.',      '2026-08-12 14:15:00', 'open',     NULL,                                      NULL),
(2, 'Cancellation Issue',   'Did not receive refund after host cancelled booking.',             '2026-08-01 09:00:00', 'resolved', 'Full refund issued to guest account.',   '2026-08-02 11:00:00');

-- 9.11 Reports
INSERT INTO reports (reported_by, reported_item_type, reported_item_id, reason, submission_date, report_status) VALUES
(2, 'property', 1, 'Misleading photos and incorrect location details listed.', '2026-08-11 16:20:00', 'pending'),
(8, 'user',     3, 'Spam messaging and fake booking requests.',                '2026-08-13 18:00:00', 'pending'),
(4, 'review',   1, 'Guest review contains offensive language.',                '2026-08-14 08:45:00', 'reviewed');


-- =====================================================================
-- 10. FUNCTIONAL QUERIES (user-story reference — kept from module
--     files, corrected where they referenced wrong column names)
-- =====================================================================

-- US03: Search active homestays by location
SELECT p.property_id, p.property_name, p.location, p.price_per_night, p.maximum_guests,
       ph.photo_url AS cover_photo
FROM properties p
LEFT JOIN property_photos ph ON p.property_id = ph.property_id AND ph.is_cover = TRUE
WHERE p.location LIKE '%Ella%' AND p.active_status = 'active';

-- US04: Full property details with facilities
SELECT p.property_id, p.property_name, p.location, p.description, p.contact_information,
       p.price_per_night, p.maximum_guests,
       GROUP_CONCAT(DISTINCT f.facility_name ORDER BY f.facility_name SEPARATOR ', ') AS available_facilities
FROM properties p
LEFT JOIN property_facilities pf ON p.property_id = pf.property_id
LEFT JOIN facilities f ON pf.facility_id = f.facility_id
WHERE p.property_id = 1
GROUP BY p.property_id;

-- US06: View invoice for a booking
SELECT * FROM invoices WHERE booking_id = 1;

-- US25: View all complaints with submitter details
SELECT c.complaint_id, u.name AS submitted_by_user, u.email AS user_email,
       c.category, c.description, c.submission_date, c.complaint_status,
       c.resolution_details, c.resolution_date
FROM complaints c
JOIN users u ON c.submitted_by = u.user_id
ORDER BY c.submission_date DESC;

-- US26: View reports, filterable by target type
SELECT r.report_id, u.name AS reported_by_user, r.reported_item_type, r.reported_item_id,
       r.reason, r.submission_date, r.report_status
FROM reports r
JOIN users u ON r.reported_by = u.user_id
WHERE r.reported_item_type = 'review' AND r.report_status = 'pending';

-- US28: Admin view of all property listings with corrected owner-contact
-- join (original file joined on u.phoneNumber / u.userId, which do not
-- exist in this schema — fixed to phone_number / user_id)
SELECT p.property_id, p.property_name, p.location, p.price_per_night, p.maximum_guests,
       p.active_status, u.name AS host_name, u.phone_number AS host_contact
FROM properties p
INNER JOIN users u ON p.host_id = u.user_id;