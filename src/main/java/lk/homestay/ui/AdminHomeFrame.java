package lk.homestay.ui;

import lk.homestay.model.enums.Role;
import lk.homestay.service.AuthService;
import lk.homestay.ui.admin.AdminComplaintsPanel;
import lk.homestay.ui.admin.AdminListingsPanel;
import lk.homestay.ui.admin.AdminReportsPanel;
import lk.homestay.ui.admin.AdminReviewsPanel;
import lk.homestay.ui.admin.AdminUsersPanel;
import lk.homestay.util.Session;
import lk.homestay.util.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/** Administrator window (US21): five tabs and Logout. Only an admin can open it. */
public class AdminHomeFrame extends JFrame {
    private static final int FRAME_WIDTH = 1100;
    private static final int FRAME_HEIGHT = 720;

    private final JTabbedPane tabbedPane = new JTabbedPane();
    private final AdminUsersPanel usersPanel;
    private final AdminListingsPanel listingsPanel;
    private final AdminReviewsPanel reviewsPanel;
    private final AdminComplaintsPanel complaintsPanel;
    private final AdminReportsPanel reportsPanel;

    public AdminHomeFrame() throws ValidationException {
        Session.requireRole(Role.ADMIN);

        setTitle("Homestay Hub - Administrator");
        setSize(FRAME_WIDTH, FRAME_HEIGHT);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                Session.logout();
            }
        });
        setLayout(new BorderLayout());

        usersPanel = new AdminUsersPanel();
        listingsPanel = new AdminListingsPanel();
        reviewsPanel = new AdminReviewsPanel();
        complaintsPanel = new AdminComplaintsPanel();
        reportsPanel = new AdminReportsPanel();

        tabbedPane.addTab("Users", usersPanel);
        tabbedPane.addTab("Listings", listingsPanel);
        tabbedPane.addTab("Reviews", reviewsPanel);
        tabbedPane.addTab("Complaints", complaintsPanel);
        tabbedPane.addTab("Reports", reportsPanel);
        tabbedPane.addChangeListener(e -> refreshSelectedTab());

        add(buildTopBar(), BorderLayout.NORTH);
        add(tabbedPane, BorderLayout.CENTER);

        refreshSelectedTab();
    }

    private JPanel buildTopBar() {
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JLabel titleLabel = new JLabel("Administrator");
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 14f));
        topBar.add(titleLabel, BorderLayout.WEST);

        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(e -> handleLogout());
        topBar.add(logoutButton, BorderLayout.EAST);
        return topBar;
    }

    private void handleLogout() {
        try {
            new AuthService().logout();
            new LoginFrame().setVisible(true);
            dispose();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void refreshSelectedTab() {
        switch (tabbedPane.getSelectedIndex()) {
            case 0 -> usersPanel.refresh();
            case 1 -> listingsPanel.refresh();
            case 2 -> reviewsPanel.refresh();
            case 3 -> complaintsPanel.refresh();
            case 4 -> reportsPanel.refresh();
            default -> { }
        }
    }
}
