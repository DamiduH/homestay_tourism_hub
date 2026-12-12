package lk.homestay.ui;

import lk.homestay.model.User;
import lk.homestay.model.enums.Role;
import lk.homestay.util.Session;
import lk.homestay.util.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

public class HostHomeFrame extends JFrame {
    private static final int FRAME_WIDTH = 1000;
    private static final int FRAME_HEIGHT = 700;

    private final JTabbedPane tabbedPane;
    private final Component[] tabComponents;

    public HostHomeFrame() throws ValidationException {
        Session.requireRole(Role.HOST);

        User currentUser = Session.getCurrentUser();
        String hostName = (currentUser != null && currentUser.getName() != null && !currentUser.getName().isBlank())
                ? currentUser.getName()
                : "Host";

        setTitle("Homestay Hub - Host: " + hostName);
        setSize(FRAME_WIDTH, FRAME_HEIGHT);
        setMinimumSize(new Dimension(FRAME_WIDTH, FRAME_HEIGHT));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        add(buildTopBar(hostName), BorderLayout.NORTH);

        tabbedPane = new JTabbedPane();
        tabComponents = new Component[5];

        tabComponents[0] = createPanelSafely("lk.homestay.ui.host.MyPropertiesPanel");
        tabComponents[1] = createPanelSafely("lk.homestay.ui.host.HostBookingsPanel");
        tabComponents[2] = createPanelSafely("lk.homestay.ui.feedback.HostReviewsPanel");
        tabComponents[3] = createPanelSafely("lk.homestay.ui.feedback.MyComplaintsPanel");
        tabComponents[4] = createPanelSafely("lk.homestay.ui.auth.ProfilePanel");

        tabbedPane.addTab("My Properties", tabComponents[0]);
        tabbedPane.addTab("Bookings", tabComponents[1]);
        tabbedPane.addTab("Reviews", tabComponents[2]);
        tabbedPane.addTab("Complaints", tabComponents[3]);
        tabbedPane.addTab("Profile", tabComponents[4]);

        tabbedPane.addChangeListener(e -> refreshSelectedTab());
        add(tabbedPane, BorderLayout.CENTER);

        refreshTabAt(0);
    }

    private JPanel buildTopBar(String hostName) {
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JLabel nameLabel = new JLabel(hostName);
        nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD, 14f));
        topBar.add(nameLabel, BorderLayout.WEST);

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(e -> handleLogout());
        rightPanel.add(logoutButton);

        topBar.add(rightPanel, BorderLayout.EAST);
        return topBar;
    }

    private void handleLogout() {
        try {
            logoutSafely();
            openLoginFrameSafely();
            dispose();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void logoutSafely() throws Exception {
        try {
            Class<?> authClass = Class.forName("lk.homestay.service.AuthService");
            Method logoutMethod = authClass.getMethod("logout");
            logoutMethod.invoke(null);
        } catch (ClassNotFoundException | NoSuchMethodException ex) {
            Session.logout();
        } catch (java.lang.reflect.InvocationTargetException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof Exception exc) {
                throw exc;
            }
            throw new Exception(cause);
        }
    }

    private void openLoginFrameSafely() {
        try {
            Class<?> loginClass = Class.forName("lk.homestay.ui.LoginFrame");
            Constructor<?> ctor = loginClass.getConstructor();
            Object frameObj = ctor.newInstance();
            if (frameObj instanceof JFrame loginFrame) {
                loginFrame.setVisible(true);
            }
        } catch (ClassNotFoundException | NoSuchMethodException ignored) {
            // LoginFrame will be present once Member 2's UI is merged.
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private Component createPanelSafely(String className) {
        try {
            Class<?> panelClass = Class.forName(className);
            Constructor<?> ctor = panelClass.getConstructor();
            Object instance = ctor.newInstance();
            if (instance instanceof Component component) {
                return component;
            }
        } catch (Exception ignored) {
            // Other members' panels or upcoming host panels may not be compiled yet.
        }
        return createPlaceholderPanel(className);
    }

    private JPanel createPlaceholderPanel(String className) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        JLabel label = new JLabel("Pending panel: " + className);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(label);
        panel.add(Box.createVerticalStrut(8));
        JComponent hint = new JLabel("This tab will refresh automatically once the panel class is present.");
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(hint);
        return panel;
    }

    private void refreshSelectedTab() {
        int index = tabbedPane.getSelectedIndex();
        if (index >= 0) {
            refreshTabAt(index);
        }
    }

    private void refreshTabAt(int index) {
        if (index < 0 || index >= tabComponents.length) {
            return;
        }
        Component comp = tabComponents[index];
        if (comp == null) {
            return;
        }
        try {
            Method refreshMethod = comp.getClass().getMethod("refresh");
            refreshMethod.invoke(comp);
        } catch (NoSuchMethodException ignored) {
            // Placeholder or panel without refresh() yet.
        } catch (Exception ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            if (cause instanceof Exception exc) {
                UiUtil.handle(this, exc);
            } else {
                UiUtil.handle(this, new RuntimeException(cause));
            }
        }
    }

    public static void main(String[] args) {
        javax.swing.SwingUtilities.invokeLater(() -> {
            try {
                HostHomeFrame frame = new HostHomeFrame();
                frame.setVisible(true);
            } catch (Exception ex) {
                UiUtil.handle(null, ex);
            }
        });
    }
}