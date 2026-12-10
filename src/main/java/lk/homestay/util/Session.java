package lk.homestay.util;

import lk.homestay.model.User;
import lk.homestay.model.enums.Role;

/** Holds the logged-in user. */
public class Session {
    private static User currentUser;

    public static void login(User user) { currentUser = user; }
    public static void logout() { currentUser = null; }
    public static User getCurrentUser() { return currentUser; }
    public static int currentUserId() { return currentUser == null ? 0 : currentUser.getUserId(); }
    public static Role currentRole() { return currentUser == null ? null : currentUser.getRole(); }

    public static void requireRole(Role... allowed) throws ValidationException {
        Role r = currentRole();
        if (r != null) for (Role a : allowed) if (a == r) return;
        throw new ValidationException("You do not have permission to do this.");
    }
}
