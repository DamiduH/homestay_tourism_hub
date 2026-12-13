package lk.homestay;

import lk.homestay.model.Administrator;
import lk.homestay.model.Guest;
import lk.homestay.model.Host;
import lk.homestay.model.User;
import lk.homestay.model.enums.AccountStatus;
import lk.homestay.ui.UiUtil;
import lk.homestay.util.Session;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Window;
import java.lang.reflect.InvocationTargetException;

/**
 * Test launcher (master 4.6): opens any panel or home frame as a stub user, before login exists.
 * Usage: DevLauncher userId role fully.qualified.ClassName
 * Example: DevLauncher 1 guest lk.homestay.ui.guest.SearchPanel
 */
public class DevLauncher {
    static final String USAGE = "Usage: DevLauncher <userId> <guest|host|admin> <fully.qualified.ClassName>";

    public static void main(String[] args) {
        if (args.length != 3) {
            exitWithUsage();
            return;
        }
        int userId;
        try {
            userId = Integer.parseInt(args[0].trim());
        } catch (NumberFormatException e) {
            exitWithUsage();
            return;
        }
        User user = stubUser(args[1].trim().toLowerCase(), userId);
        if (user == null || userId < 1) {
            exitWithUsage();
            return;
        }
        Class<?> type;
        try {
            type = Class.forName(args[2].trim());
        } catch (ClassNotFoundException e) {
            System.out.println("Class not found: " + args[2]);
            exitWithUsage();
            return;
        }
        if (!JPanel.class.isAssignableFrom(type) && !Window.class.isAssignableFrom(type)) {
            System.out.println(args[2] + " is not a JPanel or a frame.");
            exitWithUsage();
            return;
        }

        Session.login(user);
        String role = args[1].trim().toLowerCase();
        SwingUtilities.invokeLater(() -> open(type, role, userId));
    }

    private static void open(Class<?> type, String role, int userId) {
        try {
            Object component = type.getConstructor().newInstance();
            if (component instanceof Window window) {
                window.setVisible(true);
                return;
            }
            JPanel panel = (JPanel) component;
            JFrame frame = new JFrame("DEV: " + type.getSimpleName() + " as " + role + " " + userId);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(1000, 700);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(panel);
            frame.setVisible(true);
            refreshIfPossible(panel);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            UiUtil.handle(null, cause instanceof Exception ex ? ex : e);
        } catch (ReflectiveOperationException e) {
            System.out.println(type.getName() + " needs a public no-argument constructor.");
        }
    }

    /** Panels load their data in refresh() (master 4.6). */
    private static void refreshIfPossible(JPanel panel) {
        try {
            panel.getClass().getMethod("refresh").invoke(panel);
        } catch (NoSuchMethodException e) {
            // Panel has no refresh(); nothing to load.
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            UiUtil.handle(panel, cause instanceof Exception ex ? ex : e);
        } catch (IllegalAccessException e) {
            // refresh() is not public; skip.
        }
    }

    /** A user with only the id (and active status) set. */
    static User stubUser(String role, int userId) {
        User user;
        switch (role) {
            case "guest" -> user = new Guest();
            case "host" -> user = new Host();
            case "admin", "administrator" -> user = new Administrator();
            default -> {
                return null;
            }
        }
        user.setUserId(userId);
        user.setAccountStatus(AccountStatus.ACTIVE);
        return user;
    }

    private static void exitWithUsage() {
        System.out.println(USAGE);
        System.exit(1);
    }
}
