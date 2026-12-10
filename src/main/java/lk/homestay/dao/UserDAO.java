package lk.homestay.dao;

import lk.homestay.model.*;
import lk.homestay.model.enums.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

/** Every method throws DataAccessException on SQL failure. */
public interface UserDAO {
    User findById(int userId);
    User findByEmail(String email);
    boolean emailExists(String email);
    boolean nicExists(String nicNumber);
    int insert(User user);
    boolean updateProfile(User user);
    List<User> findAllGuestsAndHosts();
    boolean updateStatus(int userId, AccountStatus status);
}
