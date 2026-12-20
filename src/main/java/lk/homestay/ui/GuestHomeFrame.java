package lk.homestay.ui;

import lk.homestay.model.User;
import lk.homestay.model.enums.Role;
import lk.homestay.service.AuthService;
import lk.homestay.service.ComplaintService;
import lk.homestay.ui.auth.ProfilePanel;
import lk.homestay.ui.feedback.MyComplaintsPanel;
import lk.homestay.ui.guest.MyBookingsPanel;
import lk.homestay.ui.guest.SearchPanel;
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

public class GuestHomeFrame extends JFrame {
    private static final int FRAME_WIDTH = 1000;
    private static final int FRAME_HEIGHT = 700;

    private final AuthService authService;
    private final JLabel guestNameLabel;
    private final JButton logoutButton;
    private final JTabbedPane tabbedPane;
    private final SearchPanel searchPanel;
    private final MyBookingsPanel myBookingsPanel;
    private final MyComplaintsPanel myComplaintsPanel;
    private final ProfilePanel profilePanel;

    public GuestHomeFrame() throws ValidationException {
        Session.requireRole(Role.GUEST);
        this.authService = new AuthService();

        User currentUser = Session.getCurrentUser();
        String guestName = (currentUser != null && currentUser.getName() != null && !currentUser.getName().isBlank())
                ? currentUser.getName()
                : "Guest";

        setTitle("Homestay Hub - Guest: " + guestName);
        setSize(FRAME_WIDTH, FRAME_HEIGHT);
        setMinimumSize(new Dimension(FRAME_WIDTH, FRAME_HEIGHT));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        JPanel topBarPanel = new JPanel(new BorderLayout());
        topBarPanel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        guestNameLabel = new JLabel(guestName);
        guestNameLabel.setFont(guestNameLabel.getFont().deriveFont(Font.BOLD, 14f));
        topBarPanel.add(guestNameLabel, BorderLayout.WEST);

        JPanel rightBarPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        logoutButton = new JButton("Logout");
        logoutButton.addActionListener(e -> handleLogout());
        rightBarPanel.add(logoutButton);
        topBarPanel.add(rightBarPanel, BorderLayout.EAST);

        add(topBarPanel, BorderLayout.NORTH);

        tabbedPane = new JTabbedPane();
        searchPanel = new SearchPanel();
        myBookingsPanel = new MyBookingsPanel();
        myComplaintsPanel = new MyComplaintsPanel(new ComplaintService());
        profilePanel = new ProfilePanel();

        tabbedPane.addTab("Search", searchPanel);
        tabbedPane.addTab("My Bookings", myBookingsPanel);
        tabbedPane.addTab("Complaints", myComplaintsPanel);
        tabbedPane.addTab("Profile", profilePanel);

        tabbedPane.addChangeListener(e -> refreshSelectedTab());
        add(tabbedPane, BorderLayout.CENTER);

        refreshTabAt(0);
    }

    private void handleLogout() {
        try {
            authService.logout();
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
                case 0 -> searchPanel.refresh();
                case 1 -> myBookingsPanel.refresh();
                case 2 -> myComplaintsPanel.refresh();
                case 3 -> profilePanel.refresh();
                default -> { }
            }
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }
}
