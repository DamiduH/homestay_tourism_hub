package lk.homestay.ui;

import lk.homestay.dao.impl.MySqlPropertyDAO;
import lk.homestay.model.User;
import lk.homestay.model.enums.Role;
import lk.homestay.service.AuthService;
import lk.homestay.service.ComplaintService;
import lk.homestay.service.ReviewService;
import lk.homestay.ui.auth.ProfilePanel;
import lk.homestay.ui.feedback.HostReviewsPanel;
import lk.homestay.ui.feedback.MyComplaintsPanel;
import lk.homestay.ui.host.HostBookingsPanel;
import lk.homestay.ui.host.MyPropertiesPanel;
import lk.homestay.util.Session;
import lk.homestay.util.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;

public class HostHomeFrame extends JFrame {
    private static final int FRAME_WIDTH = 1000;
    private static final int FRAME_HEIGHT = 700;

    private final JTabbedPane tabbedPane;
    private final MyPropertiesPanel myPropertiesPanel;
    private final HostBookingsPanel hostBookingsPanel;
    private final HostReviewsPanel hostReviewsPanel;
    private final MyComplaintsPanel myComplaintsPanel;
    private final ProfilePanel profilePanel;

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
        myPropertiesPanel = new MyPropertiesPanel();
        hostBookingsPanel = new HostBookingsPanel();
        hostReviewsPanel = new HostReviewsPanel(new ReviewService(null, new MySqlPropertyDAO()));
        myComplaintsPanel = new MyComplaintsPanel(new ComplaintService());
        profilePanel = new ProfilePanel();

        tabbedPane.addTab("My Properties", myPropertiesPanel);
        tabbedPane.addTab("Bookings", hostBookingsPanel);
        tabbedPane.addTab("Reviews", hostReviewsPanel);
        tabbedPane.addTab("Complaints", myComplaintsPanel);
        tabbedPane.addTab("Profile", profilePanel);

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
            new AuthService().logout();
            new LoginFrame().setVisible(true);
            dispose();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void refreshSelectedTab() {
        refreshTabAt(tabbedPane.getSelectedIndex());
    }

    private void refreshTabAt(int index) {
        try {
            switch (index) {
                case 0 -> myPropertiesPanel.refresh();
                case 1 -> hostBookingsPanel.refresh();
                case 2 -> hostReviewsPanel.refresh();
                case 3 -> myComplaintsPanel.refresh();
                case 4 -> profilePanel.refresh();
                default -> { }
            }
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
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