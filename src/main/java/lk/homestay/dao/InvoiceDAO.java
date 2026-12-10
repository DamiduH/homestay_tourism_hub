package lk.homestay.dao;

import lk.homestay.model.*;
import lk.homestay.model.enums.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

/** Every method throws DataAccessException on SQL failure. */
public interface InvoiceDAO {
    int insert(Invoice invoice, Connection con);
    Invoice findByBookingId(int bookingId);
}
