USE homestay_tourism_hub;

-- Run this file after final_database.sql and its seed data.
-- Expected failures are intentional. Execute with a MySQL client configured to
-- continue after errors so every labeled statement is attempted.

-- RULE 1 FAIL: host_id = 1 is a guest, so this INSERT should throw an error.
SELECT 'RULE 1 FAIL - guest cannot own a property' AS test_case;
INSERT INTO properties
    (host_id, property_name, location, description, contact_information,
     price_per_night, maximum_guests, active_status)
VALUES
    (1, 'RULE TEST invalid host property', 'Test Location', 'Intentional failure',
     '+94000000001', 1000.00, 2, 'active');

-- RULE 1 SUCCESS: host_id = 4 belongs to a host, so this INSERT should succeed.
SELECT 'RULE 1 SUCCESS - valid host can own a property' AS test_case;
INSERT INTO properties
    (host_id, property_name, location, description, contact_information,
     price_per_night, maximum_guests, active_status)
VALUES
    (4, 'RULE TEST valid host property', 'Test Location', 'Intentional test row',
     '+94000000002', 1000.00, 2, 'active');

-- RULE 2 FAIL: guest_id = 4 is a host, so this INSERT should throw an error.
SELECT 'RULE 2 FAIL - host cannot make a guest booking' AS test_case;
INSERT INTO bookings
    (guest_id, property_id, check_in_date, check_out_date, number_of_guests,
     booking_status, booking_date)
VALUES
    (4, 2, '2027-01-10', '2027-01-12', 1, 'confirmed', '2026-09-13 09:00:00');

-- RULE 2 SUCCESS: guest_id = 1 is a guest and these dates are available.
SELECT 'RULE 2 SUCCESS - valid guest can make a booking' AS test_case;
INSERT INTO bookings
    (guest_id, property_id, check_in_date, check_out_date, number_of_guests,
     booking_status, booking_date)
VALUES
    (1, 2, '2027-01-10', '2027-01-12', 1, 'confirmed', '2026-09-13 09:05:00');

-- RULE 3 FAIL: property 1 allows at most 4 guests; this requests 5.
SELECT 'RULE 3 FAIL - guest count exceeds property capacity' AS test_case;
INSERT INTO bookings
    (guest_id, property_id, check_in_date, check_out_date, number_of_guests,
     booking_status, booking_date)
VALUES
    (2, 1, '2027-02-01', '2027-02-03', 5, 'confirmed', '2026-09-13 09:10:00');

-- RULE 3 SUCCESS: property 1 allows 4 guests and these dates are available.
SELECT 'RULE 3 SUCCESS - guest count is within capacity' AS test_case;
INSERT INTO bookings
    (guest_id, property_id, check_in_date, check_out_date, number_of_guests,
     booking_status, booking_date)
VALUES
    (2, 1, '2027-02-01', '2027-02-03', 4, 'confirmed', '2026-09-13 09:15:00');

-- RULE 4 FAIL: booking 3 confirms property 3 for 2026-09-20 through 2026-09-24.
SELECT 'RULE 4 FAIL - overlapping confirmed booking' AS test_case;
INSERT INTO bookings
    (guest_id, property_id, check_in_date, check_out_date, number_of_guests,
     booking_status, booking_date)
VALUES
    (1, 3, '2026-09-22', '2026-09-26', 1, 'confirmed', '2026-09-13 09:20:00');

-- RULE 4 SUCCESS: this booking starts when booking 3 ends, so it does not overlap.
SELECT 'RULE 4 SUCCESS - non-overlapping confirmed booking' AS test_case;
INSERT INTO bookings
    (guest_id, property_id, check_in_date, check_out_date, number_of_guests,
     booking_status, booking_date)
VALUES
    (1, 3, '2026-09-24', '2026-09-27', 1, 'confirmed', '2026-09-13 09:25:00');

-- RULE 5 FAIL: property 3 has confirmed booking 3 during these dates.
SELECT 'RULE 5 FAIL - unavailable dates overlap confirmed booking' AS test_case;
INSERT INTO property_unavailable_dates
    (property_id, start_date, end_date, reason)
VALUES
    (3, '2026-09-21', '2026-09-23', 'Intentional overlap failure');

-- RULE 5 SUCCESS: these unavailable dates do not overlap a confirmed booking.
SELECT 'RULE 5 SUCCESS - non-overlapping unavailable dates' AS test_case;
INSERT INTO property_unavailable_dates
    (property_id, start_date, end_date, reason)
VALUES
    (3, '2027-03-01', '2027-03-05', 'Intentional test row');

-- RULE 5 FAIL (reverse direction): a booking overlaps the blocked range above.
SELECT 'RULE 5 FAIL - booking overlaps unavailable dates' AS test_case;
INSERT INTO bookings
    (guest_id, property_id, check_in_date, check_out_date, number_of_guests,
     booking_status, booking_date)
VALUES
    (1, 3, '2027-03-02', '2027-03-04', 1, 'confirmed', '2026-09-13 09:27:00');

-- RULE 5 SUCCESS (reverse direction): this booking starts after the blocked range.
SELECT 'RULE 5 SUCCESS - booking avoids unavailable dates' AS test_case;
INSERT INTO bookings
    (guest_id, property_id, check_in_date, check_out_date, number_of_guests,
     booking_status, booking_date)
VALUES
    (1, 3, '2027-03-05', '2027-03-07', 1, 'confirmed', '2026-09-13 09:28:00');

-- RULE 6 FAIL: booking 3 is confirmed, not completed.
SELECT 'RULE 6 FAIL - review for confirmed booking' AS test_case;
INSERT INTO reviews
    (guest_id, property_id, booking_id, rating, comment)
VALUES
    (3, 3, 3, 5, 'Intentional status failure');

-- RULE 6 FAIL: booking 1 belongs to guest 1, not guest 2.
SELECT 'RULE 6 FAIL - review guest does not match booking' AS test_case;
INSERT INTO reviews
    (guest_id, property_id, booking_id, rating, comment)
VALUES
    (2, 1, 1, 5, 'Intentional guest mismatch failure');

-- RULE 6 SUCCESS: booking 1 is completed and this review matches its guest/property.
-- This uses a new booking because booking 1 already has the seeded review.
SELECT 'RULE 6 SUCCESS - review matches completed booking' AS test_case;
INSERT INTO bookings
    (guest_id, property_id, check_in_date, check_out_date, number_of_guests,
     booking_status, booking_date)
VALUES
    (1, 5, '2027-04-01', '2027-04-03', 1, 'completed', '2026-09-13 09:30:00');
INSERT INTO reviews
    (guest_id, property_id, booking_id, rating, comment)
VALUES
    (1, 5, LAST_INSERT_ID(), 5, 'Valid completed-booking review');

-- RULE 7 FAIL: check-in must be earlier than check-out.
SELECT 'RULE 7 FAIL - check-in is after check-out' AS test_case;
INSERT INTO bookings
    (guest_id, property_id, check_in_date, check_out_date, number_of_guests,
     booking_status, booking_date)
VALUES
    (1, 4, '2027-05-10', '2027-05-08', 1, 'confirmed', '2026-09-13 09:35:00');

-- RULE 8 FAIL: rating 6 is outside the allowed range 1 to 5.
SELECT 'RULE 8 FAIL - rating is outside 1 to 5' AS test_case;
INSERT INTO reviews
    (guest_id, property_id, booking_id, rating, comment)
VALUES
    (1, 1, 1, 6, 'Intentional rating failure');

-- RULE 9 FAIL: a host must have a non-NULL NIC number.
SELECT 'RULE 9 FAIL - host without NIC number' AS test_case;
INSERT INTO users
    (name, email, password, phone_number, nic_number, nationality, role)
VALUES
    ('RULE TEST invalid host', 'rule-test-host@example.com', 'test-password',
     '+94000000003', NULL, NULL, 'host');

-- RULE 9 FAIL: a guest must have a non-NULL nationality.
SELECT 'RULE 9 FAIL - guest without nationality' AS test_case;
INSERT INTO users
    (name, email, password, phone_number, nic_number, nationality, role)
VALUES
    ('RULE TEST invalid guest', 'rule-test-guest@example.com', 'test-password',
     '+94000000004', NULL, NULL, 'guest');

-- RULE 9 FAIL: role values outside guest, host, and admin are rejected.
SELECT 'RULE 9 FAIL - invalid user role' AS test_case;
INSERT INTO users
    (name, email, password, phone_number, nic_number, nationality, role)
VALUES
    ('RULE TEST invalid role', 'rule-test-invalid-role@example.com', 'test-password',
     '+94000000007', NULL, NULL, 'traveler');

-- RULE 9 SUCCESS: this host supplies the required NIC number.
SELECT 'RULE 9 SUCCESS - host has required NIC number' AS test_case;
INSERT INTO users
    (name, email, password, phone_number, nic_number, nationality, role)
VALUES
    ('RULE TEST valid host', 'rule-test-valid-host@example.com', 'test-password',
     '+94000000005', 'TEST-NIC-001', NULL, 'host');

-- RULE 9 SUCCESS: this guest supplies the required nationality.
SELECT 'RULE 9 SUCCESS - guest has required nationality' AS test_case;
INSERT INTO users
    (name, email, password, phone_number, nic_number, nationality, role)
VALUES
    ('RULE TEST valid guest', 'rule-test-valid-guest@example.com', 'test-password',
     '+94000000006', NULL, 'Sri Lankan', 'guest');

-- RULE 10 FAIL: cancelled bookings require cancelled_at and cancelled_by.
SELECT 'RULE 10 FAIL - cancelled booking lacks cancellation metadata' AS test_case;
INSERT INTO bookings
    (guest_id, property_id, check_in_date, check_out_date, number_of_guests,
     booking_status, booking_date, cancelled_at, cancelled_by,
     cancellation_reason)
VALUES
    (1, 4, '2027-06-01', '2027-06-03', 1, 'cancelled',
     '2026-09-13 09:40:00', NULL, NULL, 'Intentional cancellation failure');

-- RULE 10 SUCCESS: a non-cancelled booking must have NULL cancellation metadata.
SELECT 'RULE 10 SUCCESS - confirmed booking has no cancellation metadata' AS test_case;
INSERT INTO bookings
    (guest_id, property_id, check_in_date, check_out_date, number_of_guests,
     booking_status, booking_date, cancelled_at, cancelled_by,
     cancellation_reason)
VALUES
    (1, 4, '2027-06-05', '2027-06-07', 1, 'confirmed',
     '2026-09-13 09:45:00', NULL, NULL, NULL);
