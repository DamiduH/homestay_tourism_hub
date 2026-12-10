package lk.homestay.dao;

import lk.homestay.model.*;
import lk.homestay.model.enums.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

/** Every method throws DataAccessException on SQL failure. */
public interface ComplaintDAO {
    int insert(Complaint c);
    Complaint findById(int complaintId);
    List<Complaint> findBySubmitter(int userId);
    List<Complaint> findByStatus(ComplaintStatus status);
    boolean resolve(int complaintId, String details);
}
