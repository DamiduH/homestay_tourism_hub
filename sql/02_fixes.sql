-- =====================================================================
-- 02_fixes.sql  (Member 1)
-- Closes known rule gaps in 01_schema.sql (master spec 5.3, F1 to F6).
-- Adds or replaces triggers and one view only. No table or column changes.
-- Run after 01_schema.sql, before 03_test_data.sql.
-- =====================================================================

USE homestay_tourism_hub;

DROP TRIGGER IF EXISTS trg_bookings_before_insert;
DROP TRIGGER IF EXISTS trg_bookings_before_update;
DROP TRIGGER IF EXISTS trg_invoices_before_insert;

DELIMITER $$

-- ---------------------------------------------------------------------
-- F1: Replaces trg_bookings_before_insert.
-- Keeps the original checks (guest role, capacity, no overlap with
-- confirmed bookings, no overlap with blocked dates) and adds:
--   * the guest's account must be active
--   * the property must be active
--   * the property's host account must be active
-- ---------------------------------------------------------------------
CREATE TRIGGER trg_bookings_before_insert BEFORE INSERT ON bookings
FOR EACH ROW
BEGIN
    DECLARE v_role VARCHAR(20);
    DECLARE v_guest_status VARCHAR(20);
    DECLARE v_capacity INT;
    DECLARE v_property_status VARCHAR(20);
    DECLARE v_host_status VARCHAR(20);
    DECLARE v_conflict INT;

    SELECT role, account_status INTO v_role, v_guest_status
      FROM users WHERE user_id = NEW.guest_id;
    IF v_role IS NULL OR v_role <> 'guest' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Only guest accounts can make bookings.';
    END IF;
    IF v_guest_status <> 'active' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'This guest account is deactivated and cannot make bookings.';
    END IF;

    SELECT p.maximum_guests, p.active_status, u.account_status
      INTO v_capacity, v_property_status, v_host_status
      FROM properties p
      JOIN users u ON u.user_id = p.host_id
     WHERE p.property_id = NEW.property_id;
    IF v_capacity IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'This property does not exist.';
    END IF;
    IF v_property_status <> 'active' OR v_host_status <> 'active' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'This property is not available for booking.';
    END IF;
    IF NEW.number_of_guests > v_capacity THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'The number of guests is more than this property allows.';
    END IF;

    SELECT COUNT(*) INTO v_conflict
      FROM bookings
     WHERE property_id = NEW.property_id
       AND booking_status = 'confirmed'
       AND NEW.check_in_date < check_out_date
       AND NEW.check_out_date > check_in_date;
    IF v_conflict > 0 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'The property is already booked for some of these dates.';
    END IF;

    SELECT COUNT(*) INTO v_conflict
      FROM property_unavailable_dates
     WHERE property_id = NEW.property_id
       AND NEW.check_in_date < end_date
       AND NEW.check_out_date > start_date;
    IF v_conflict > 0 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'The host has marked some of these dates as unavailable.';
    END IF;
END$$

-- ---------------------------------------------------------------------
-- F2 + F4: Replaces trg_bookings_before_update.
-- F4: when the status changes to cancelled, the old status must be
--     confirmed and cancelled_by must be the booking's guest or the
--     property's host.
-- F2: when a confirmed booking's dates, property or guest count change,
--     repeat the capacity, overlap and blocked-date checks.
-- Status-only updates (confirmed -> completed) pass straight through.
-- ---------------------------------------------------------------------
CREATE TRIGGER trg_bookings_before_update BEFORE UPDATE ON bookings
FOR EACH ROW
BEGIN
    DECLARE v_host INT;
    DECLARE v_capacity INT;
    DECLARE v_conflict INT;

    -- F4
    IF NEW.booking_status = 'cancelled' AND OLD.booking_status <> 'cancelled' THEN
        IF OLD.booking_status <> 'confirmed' THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'Only confirmed bookings can be cancelled.';
        END IF;
        SELECT host_id INTO v_host FROM properties WHERE property_id = NEW.property_id;
        IF NEW.cancelled_by IS NULL
           OR (NEW.cancelled_by <> NEW.guest_id AND NEW.cancelled_by <> v_host) THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'Only the guest or the property host can cancel this booking.';
        END IF;
    END IF;

    -- F2
    IF NEW.booking_status = 'confirmed'
       AND (NEW.check_in_date <> OLD.check_in_date
            OR NEW.check_out_date <> OLD.check_out_date
            OR NEW.property_id <> OLD.property_id
            OR NEW.number_of_guests <> OLD.number_of_guests) THEN

        SELECT maximum_guests INTO v_capacity FROM properties WHERE property_id = NEW.property_id;
        IF v_capacity IS NULL THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'This property does not exist.';
        END IF;
        IF NEW.number_of_guests > v_capacity THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'The number of guests is more than this property allows.';
        END IF;

        SELECT COUNT(*) INTO v_conflict
          FROM bookings
         WHERE property_id = NEW.property_id
           AND booking_status = 'confirmed'
           AND booking_id <> NEW.booking_id
           AND NEW.check_in_date < check_out_date
           AND NEW.check_out_date > check_in_date;
        IF v_conflict > 0 THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'The property is already booked for some of these dates.';
        END IF;

        SELECT COUNT(*) INTO v_conflict
          FROM property_unavailable_dates
         WHERE property_id = NEW.property_id
           AND NEW.check_in_date < end_date
           AND NEW.check_out_date > start_date;
        IF v_conflict > 0 THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'The host has marked some of these dates as unavailable.';
        END IF;
    END IF;
END$$

-- ---------------------------------------------------------------------
-- F3: New trg_invoices_before_insert.
-- The booking must exist and not be cancelled; number_of_nights must be
-- DATEDIFF(check_out_date, check_in_date); total_amount must be
-- nights x price_per_night.
-- ---------------------------------------------------------------------
CREATE TRIGGER trg_invoices_before_insert BEFORE INSERT ON invoices
FOR EACH ROW
BEGIN
    DECLARE v_status VARCHAR(20);
    DECLARE v_nights INT;

    SELECT booking_status, DATEDIFF(check_out_date, check_in_date)
      INTO v_status, v_nights
      FROM bookings WHERE booking_id = NEW.booking_id;

    IF v_status IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'The booking for this invoice does not exist.';
    END IF;
    IF v_status = 'cancelled' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'An invoice cannot be created for a cancelled booking.';
    END IF;
    IF NEW.number_of_nights <> v_nights THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Invoice nights do not match the booking dates.';
    END IF;
    IF NEW.total_amount <> NEW.number_of_nights * NEW.price_per_night THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Invoice total must equal nights x price per night.';
    END IF;
END$$

DELIMITER ;

-- ---------------------------------------------------------------------
-- F5: v_active_properties now hides properties of deactivated hosts.
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW v_active_properties AS
SELECT p.property_id, p.property_name, p.location, p.price_per_night,
       p.maximum_guests, u.name AS host_name, u.phone_number AS host_contact
FROM properties p
JOIN users u ON p.host_id = u.user_id
WHERE p.active_status = 'active'
  AND u.account_status = 'active';

-- ---------------------------------------------------------------------
-- F6: Turn on the event scheduler so ev_complete_past_bookings runs daily.
-- Needs an admin account (root). Main also calls
-- BookingService.completePastBookings() at start-up as a backup.
-- ---------------------------------------------------------------------
SET GLOBAL event_scheduler = ON;
