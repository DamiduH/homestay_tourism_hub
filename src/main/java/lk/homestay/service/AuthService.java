package lk.homestay.service;

import lk.homestay.dao.UserDAO;
import lk.homestay.dao.impl.MySqlUserDAO;
import lk.homestay.model.Guest;
import lk.homestay.model.Host;
import lk.homestay.model.User;
import lk.homestay.model.enums.AccountStatus;
import lk.homestay.model.enums.Role;
import lk.homestay.util.DataAccessException;
import lk.homestay.util.PasswordUtil;
import lk.homestay.util.Session;
import lk.homestay.util.ValidationException;
import lk.homestay.util.Validator;

import java.sql.SQLException;

/**
 * Business logic for authentication, registration, profile updates, and logout.
 */
public class AuthService {

    public static final int MIN_PASSWORD_LENGTH = 6;

    private final UserDAO userDAO;

    public AuthService() {
        this(new MySqlUserDAO());
    }

    public AuthService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public User login(String email, String password) throws ValidationException {
        if (Validator.isBlank(email) || Validator.isBlank(password)) {
            throw new ValidationException("Please enter your email and password.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        User user = userDAO.findByEmail(normalizedEmail);

        if (user == null || !PasswordUtil.hash(password).equals(user.getPassword())) {
            throw new ValidationException("Invalid email or password.");
        }

        if (user.getAccountStatus() == AccountStatus.DEACTIVATED) {
            throw new ValidationException("Your account has been deactivated. Please contact the administrator.");
        }

        Session.login(user);
        return user;
    }

    public Guest registerGuest(String name, String email, String password, String confirmPassword,
                               String phone, String nationality) throws ValidationException {
        if (Validator.isBlank(name) || Validator.isBlank(email) || Validator.isBlank(password)
                || Validator.isBlank(confirmPassword) || Validator.isBlank(phone)
                || Validator.isBlank(nationality)) {
            throw new ValidationException("Please fill in all required fields.");
        }

        String cleanName = name.trim();
        String cleanEmail = email.trim().toLowerCase();
        String cleanPhone = phone.trim();
        String cleanNationality = nationality.trim();

        validateCommonFields(cleanName, cleanEmail, cleanPhone);

        if (Validator.exceedsLength(cleanNationality, 50)) {
            throw new ValidationException("Nationality must be 50 characters or fewer.");
        }

        validatePasswords(password, confirmPassword);

        if (userDAO.emailExists(cleanEmail)) {
            throw new ValidationException("This email is already registered.");
        }

        Guest guest = new Guest();
        guest.setName(cleanName);
        guest.setEmail(cleanEmail);
        guest.setPassword(PasswordUtil.hash(password));
        guest.setPhoneNumber(cleanPhone);
        guest.setNationality(cleanNationality);
        guest.setAccountStatus(AccountStatus.ACTIVE);

        try {
            int generatedId = userDAO.insert(guest);
            guest.setUserId(generatedId);
            return guest;
        } catch (DataAccessException e) {
            throw mapDuplicateException(e, false);
        }
    }

    public Host registerHost(String name, String email, String password, String confirmPassword,
                             String phone, String nicNumber) throws ValidationException {
        if (Validator.isBlank(name) || Validator.isBlank(email) || Validator.isBlank(password)
                || Validator.isBlank(confirmPassword) || Validator.isBlank(phone)
                || Validator.isBlank(nicNumber)) {
            throw new ValidationException("Please fill in all required fields.");
        }

        String cleanName = name.trim();
        String cleanEmail = email.trim().toLowerCase();
        String cleanPhone = phone.trim();
        String cleanNic = nicNumber.trim().toUpperCase();

        validateCommonFields(cleanName, cleanEmail, cleanPhone);

        if (!Validator.isValidNic(cleanNic)) {
            throw new ValidationException("Please enter a valid NIC (9 digits with V or X, or 12 digits).");
        }

        validatePasswords(password, confirmPassword);

        if (userDAO.emailExists(cleanEmail)) {
            throw new ValidationException("This email is already registered.");
        }
        if (userDAO.nicExists(cleanNic)) {
            throw new ValidationException("This NIC is already registered.");
        }

        Host host = new Host();
        host.setName(cleanName);
        host.setEmail(cleanEmail);
        host.setPassword(PasswordUtil.hash(password));
        host.setPhoneNumber(cleanPhone);
        host.setNicNumber(cleanNic);
        host.setAccountStatus(AccountStatus.ACTIVE);

        try {
            int generatedId = userDAO.insert(host);
            host.setUserId(generatedId);
            return host;
        } catch (DataAccessException e) {
            throw mapDuplicateException(e, true);
        }
    }

    public void updateProfile(String name, String email, String phone, String nationalityOrNic)
            throws ValidationException {
        Session.requireRole(Role.GUEST, Role.HOST);
        User currentUser = Session.getCurrentUser();

        if (Validator.isBlank(name) || Validator.isBlank(email)
                || Validator.isBlank(phone) || Validator.isBlank(nationalityOrNic)) {
            throw new ValidationException("Please fill in all required fields.");
        }

        String cleanName = name.trim();
        String cleanEmail = email.trim().toLowerCase();
        String cleanPhone = phone.trim();
        String cleanExtra = nationalityOrNic.trim();

        validateCommonFields(cleanName, cleanEmail, cleanPhone);

        if (currentUser instanceof Guest) {
            if (Validator.exceedsLength(cleanExtra, 50)) {
                throw new ValidationException("Nationality must be 50 characters or fewer.");
            }
        } else if (currentUser instanceof Host) {
            cleanExtra = cleanExtra.toUpperCase();
            if (!Validator.isValidNic(cleanExtra)) {
                throw new ValidationException("Please enter a valid NIC (9 digits with V or X, or 12 digits).");
            }
        }

        if (!cleanEmail.equals(currentUser.getEmail()) && userDAO.emailExists(cleanEmail)) {
            throw new ValidationException("This email is already registered.");
        }

        if (currentUser instanceof Host) {
            Host host = (Host) currentUser;
            if (!cleanExtra.equals(host.getNicNumber()) && userDAO.nicExists(cleanExtra)) {
                throw new ValidationException("This NIC is already registered.");
            }
        }

        currentUser.setName(cleanName);
        currentUser.setEmail(cleanEmail);
        currentUser.setPhoneNumber(cleanPhone);
        if (currentUser instanceof Guest) {
            ((Guest) currentUser).setNationality(cleanExtra);
        } else if (currentUser instanceof Host) {
            ((Host) currentUser).setNicNumber(cleanExtra);
        }

        try {
            userDAO.updateProfile(currentUser);
            Session.login(currentUser);
        } catch (DataAccessException e) {
            throw mapDuplicateException(e, currentUser instanceof Host);
        }
    }

    public void logout() {
        Session.logout();
    }

    private void validateCommonFields(String name, String email, String phone) throws ValidationException {
        if (Validator.exceedsLength(name, 100)) {
            throw new ValidationException("Name must be 100 characters or fewer.");
        }
        if (!Validator.isValidEmail(email) || Validator.exceedsLength(email, 150)) {
            throw new ValidationException("Please enter a valid email address.");
        }
        if (!Validator.isValidPhone(phone)) {
            throw new ValidationException("Phone number must be 10 digits starting with 07.");
        }
    }

    private void validatePasswords(String password, String confirmPassword) throws ValidationException {
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("Password must be at least 6 characters.");
        }
        if (!password.equals(confirmPassword)) {
            throw new ValidationException("Passwords do not match.");
        }
    }

    private ValidationException mapDuplicateException(DataAccessException e, boolean isHost) {
        Throwable cause = e.getCause();
        if (cause instanceof SQLException) {
            SQLException sqlEx = (SQLException) cause;
            if ("23000".equals(sqlEx.getSQLState())) {
                String msg = sqlEx.getMessage() != null ? sqlEx.getMessage().toLowerCase() : "";
                if (isHost && msg.contains("nic")) {
                    return new ValidationException("This NIC is already registered.");
                }
                return new ValidationException("This email is already registered.");
            }
        }
        throw e;
    }
}
