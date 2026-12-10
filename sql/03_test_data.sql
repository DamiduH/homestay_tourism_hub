-- =====================================================================
-- 03_test_data.sql  (Member 1)
-- Shared test data (master spec 5.4). Run on a fresh server in order:
--   01_schema.sql, 02_fixes.sql, 03_test_data.sql
-- Re-run all three to reset before every full test run or demo.
-- Added rows assume testing ends before 2027-03-10. If it runs later,
-- move booking 5 and the blocked period forward.
-- =====================================================================

USE homestay_tourism_hub;

-- Every seed account gets the password Test@123 (SHA-256, lowercase hex).
UPDATE users SET password = SHA2('Test@123', 256);

-- Property 6 (added): active listing owned by deactivated host 6 (Amal).
-- Used to check that a deactivated host's listings are hidden.
INSERT INTO properties (property_id, host_id, property_name, location, description,
                        contact_information, price_per_night, maximum_guests, active_status) VALUES
(6, 6, 'Ella Valley Rooms', 'Ella',
 'Simple rooms overlooking the Ella valley, a short walk from the town centre.',
 '+94776677889', 7000.00, 2, 'active');

INSERT INTO property_photos (property_id, photo_url, is_cover) VALUES
(6, 'https://storage.tourismhub.lk/props/p6_cover.jpg', TRUE);

INSERT INTO property_facilities (property_id, facility_id) VALUES
(6,1),(6,3),(6,10);

-- Booking 5 (added): Nimal at property 1, 3 nights, confirmed.
-- Used for overlap, cancellation and host booking lists.
INSERT INTO bookings (booking_id, guest_id, property_id, check_in_date, check_out_date,
                      number_of_guests, booking_status, booking_date) VALUES
(5, 1, 1, '2027-03-10', '2027-03-13', 2, 'confirmed', '2026-12-01 10:00:00');

INSERT INTO invoices (booking_id, issue_date, number_of_nights, price_per_night, total_amount) VALUES
(5, '2026-12-01 10:00:00', 3, 8500.00, 25500.00);

-- Booking 6 (added): Kamal at property 4, 2 nights, completed, no review.
-- Used to test leaving a review.
INSERT INTO bookings (booking_id, guest_id, property_id, check_in_date, check_out_date,
                      number_of_guests, booking_status, booking_date) VALUES
(6, 2, 4, '2026-10-01', '2026-10-03', 2, 'completed', '2026-09-15 14:00:00');

INSERT INTO invoices (booking_id, issue_date, number_of_nights, price_per_night, total_amount) VALUES
(6, '2026-09-15 14:00:00', 2, 6800.00, 13600.00);

-- Blocked period (added): property 1, 2027-04-01 to 2027-04-05.
INSERT INTO property_unavailable_dates (property_id, start_date, end_date, reason) VALUES
(1, '2027-04-01', '2027-04-05', 'Renovation');

-- Quick check after running (expected: 6 properties, 6 bookings, 5 invoices):
-- SELECT (SELECT COUNT(*) FROM properties) AS properties,
--        (SELECT COUNT(*) FROM bookings)   AS bookings,
--        (SELECT COUNT(*) FROM invoices)   AS invoices;
