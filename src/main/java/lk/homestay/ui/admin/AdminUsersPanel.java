package lk.homestay.ui.admin;

import lk.homestay.model.User;
import lk.homestay.model.enums.AccountStatus;
import lk.homestay.model.enums.Role;
import lk.homestay.service.AdminService;
import lk.homestay.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Guest and host accounts (US22), with deactivate (US23) and reactivate (US30). */
public class AdminUsersPanel extends JPanel {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final String[] COLUMNS =
            {"ID", "User ID", "Name", "Email", "Role", "Status", "Phone", "Registered"};

    private final AdminService adminService = new AdminService();
    private final JComboBox<String> filterCombo = new JComboBox<>(new String[]{"All", "Guests", "Hosts"});
    private final JButton deactivateButton = new JButton("Deactivate");
    private final JButton reactivateButton = new JButton("Reactivate");
    private final JButton refreshButton = new JButton("Refresh");
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    private List<User> users = new ArrayList<>();

    public AdminUsersPanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterBar.add(new JLabel("Show:"));
        filterBar.add(filterCombo);
        add(filterBar, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.removeColumn(table.getColumnModel().getColumn(0)); // the id stays in the model, column 0
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttonBar.add(deactivateButton);
        buttonBar.add(reactivateButton);
        buttonBar.add(refreshButton);
        add(buttonBar, BorderLayout.SOUTH);

        filterCombo.addActionListener(e -> showUsers());
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        deactivateButton.addActionListener(e -> handleDeactivate());
        reactivateButton.addActionListener(e -> handleReactivate());
        refreshButton.addActionListener(e -> refresh());
        updateButtons();
    }

    public void refresh() {
        try {
            users = adminService.getAllGuestsAndHosts();
        } catch (Exception ex) {
            users = new ArrayList<>();
            UiUtil.handle(this, ex);
        }
        showUsers();
    }

    /** Fills the table from the loaded list, using the filter. */
    private void showUsers() {
        tableModel.setRowCount(0);
        for (User user : users) {
            if (matchesFilter(user)) {
                tableModel.addRow(new Object[]{
                        user.getUserId(),
                        user.getUserId(),
                        user.getName(),
                        user.getEmail(),
                        user.getRole() == Role.HOST ? "Host" : "Guest",
                        user.getAccountStatus() == AccountStatus.ACTIVE ? "Active" : "Deactivated",
                        user.getPhoneNumber(),
                        user.getCreatedAt() == null ? "" : user.getCreatedAt().format(DATE_FMT)
                });
            }
        }
        updateButtons();
    }

    private boolean matchesFilter(User user) {
        return switch ((String) filterCombo.getSelectedItem()) {
            case "Guests" -> user.getRole() == Role.GUEST;
            case "Hosts" -> user.getRole() == Role.HOST;
            default -> true;
        };
    }

    private User getSelectedUser() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return null;
        }
        int userId = (Integer) tableModel.getValueAt(row, 0);
        for (User user : users) {
            if (user.getUserId() == userId) {
                return user;
            }
        }
        return null;
    }

    private void updateButtons() {
        User user = getSelectedUser();
        deactivateButton.setEnabled(user != null && user.getAccountStatus() == AccountStatus.ACTIVE);
        reactivateButton.setEnabled(user != null && user.getAccountStatus() == AccountStatus.DEACTIVATED);
    }

    private void handleDeactivate() {
        User user = getSelectedUser();
        if (user == null) {
            UiUtil.showError(this, "Please select a row first.");
            return;
        }
        if (!UiUtil.confirm(this, "Deactivate " + user.getName() + "? They will not be able to log in.")) {
            return;
        }
        try {
            adminService.deactivateUser(user.getUserId());
            UiUtil.showInfo(this, "Account deactivated.");
            refresh();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void handleReactivate() {
        User user = getSelectedUser();
        if (user == null) {
            UiUtil.showError(this, "Please select a row first.");
            return;
        }
        if (!UiUtil.confirm(this, "Reactivate " + user.getName() + "?")) {
            return;
        }
        try {
            adminService.reactivateUser(user.getUserId());
            UiUtil.showInfo(this, "Account reactivated.");
            refresh();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }
}
