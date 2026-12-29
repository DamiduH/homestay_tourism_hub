package lk.homestay.ui.admin;

import lk.homestay.model.Property;
import lk.homestay.model.Report;
import lk.homestay.model.enums.ReportItemType;
import lk.homestay.model.enums.ReportStatus;
import lk.homestay.service.AdminService;
import lk.homestay.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Reports (US26): shows the reported item and offers the action that fits its type. */
public class AdminReportsPanel extends JPanel {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final String[] COLUMNS =
            {"ID", "Report ID", "Type", "Item ID", "Reported by", "Reason", "Submitted", "Status"};

    private final AdminService adminService = new AdminService();
    private final JComboBox<String> filterCombo = new JComboBox<>(new String[]{"All", "Pending", "Reviewed"});
    private final JTextArea itemArea = new JTextArea(4, 40);
    private final JButton removeListingButton = new JButton("Remove listing");
    private final JButton deactivateUserButton = new JButton("Deactivate user");
    private final JButton removeReviewButton = new JButton("Remove review");
    private final JButton markReviewedButton = new JButton("Mark as reviewed");
    private final JButton refreshButton = new JButton("Refresh");
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    private List<Report> reports = new ArrayList<>(); // same order as the table rows

    public AdminReportsPanel() {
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

        itemArea.setEditable(false);
        itemArea.setLineWrap(true);
        itemArea.setWrapStyleWord(true);
        JPanel itemPanel = new JPanel(new BorderLayout(0, 4));
        itemPanel.add(new JLabel("Reported item:"), BorderLayout.NORTH);
        itemPanel.add(new JScrollPane(itemArea), BorderLayout.CENTER);

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttonBar.add(removeListingButton);
        buttonBar.add(deactivateUserButton);
        buttonBar.add(removeReviewButton);
        buttonBar.add(markReviewedButton);
        buttonBar.add(refreshButton);

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.add(itemPanel, BorderLayout.CENTER);
        bottom.add(buttonBar, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        filterCombo.addActionListener(e -> refresh());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelectedReport();
            }
        });
        removeListingButton.addActionListener(e -> handleRemoveListing());
        deactivateUserButton.addActionListener(e -> handleDeactivateUser());
        removeReviewButton.addActionListener(e -> handleRemoveReview());
        markReviewedButton.addActionListener(e -> handleMarkReviewed());
        refreshButton.addActionListener(e -> refresh());
        showSelectedReport();
    }

    public void refresh() {
        try {
            reports = adminService.getReports(getFilter());
        } catch (Exception ex) {
            reports = new ArrayList<>();
            UiUtil.handle(this, ex);
        }
        tableModel.setRowCount(0);
        for (Report report : reports) {
            tableModel.addRow(new Object[]{
                    report.getReportId(),
                    report.getReportId(),
                    formatType(report.getReportedItemType()),
                    report.getReportedItemId(),
                    report.getReportedByName(),
                    report.getReason(),
                    report.getSubmissionDate() == null ? "" : report.getSubmissionDate().format(DATE_FMT),
                    report.getReportStatus() == ReportStatus.PENDING ? "Pending" : "Reviewed"
            });
        }
        showSelectedReport();
    }

    /** null means All. */
    private ReportStatus getFilter() {
        return switch ((String) filterCombo.getSelectedItem()) {
            case "Pending" -> ReportStatus.PENDING;
            case "Reviewed" -> ReportStatus.REVIEWED;
            default -> null;
        };
    }

    private static String formatType(ReportItemType type) {
        return switch (type) {
            case PROPERTY -> "Property";
            case USER -> "User";
            case REVIEW -> "Review";
        };
    }

    private Report getSelectedReport() {
        int row = table.getSelectedRow();
        return row < 0 || row >= reports.size() ? null : reports.get(row);
    }

    private void showSelectedReport() {
        Report report = getSelectedReport();
        ReportItemType type = report == null ? null : report.getReportedItemType();
        removeListingButton.setEnabled(type == ReportItemType.PROPERTY);
        deactivateUserButton.setEnabled(type == ReportItemType.USER);
        removeReviewButton.setEnabled(type == ReportItemType.REVIEW);
        markReviewedButton.setEnabled(report == null || report.getReportStatus() == ReportStatus.PENDING);

        itemArea.setText("");
        if (report != null) {
            try {
                itemArea.setText(adminService.describeReportedItem(report) + "\nReason: " + report.getReason());
                itemArea.setCaretPosition(0);
            } catch (Exception ex) {
                UiUtil.handle(this, ex);
            }
        }
    }

    private void handleRemoveListing() {
        Report report = getSelectedReport();
        if (report == null) {
            UiUtil.showError(this, "Please select a row first.");
            return;
        }
        try {
            Property property = adminService.getListingDetails(report.getReportedItemId());
            int confirmed = adminService.countConfirmedBookings(property.getPropertyId());
            String warning = confirmed > 0
                    ? "\nWarning: this listing has " + confirmed + " confirmed booking(s)."
                    : "";
            if (!UiUtil.confirm(this, "Remove " + property.getPropertyName() + "? Guests will no longer see it." + warning)) {
                return;
            }
            adminService.removeListing(property.getPropertyId());
            UiUtil.showInfo(this, "Listing removed.");
            refresh();
            offerMarkReviewed(report);
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void handleDeactivateUser() {
        Report report = getSelectedReport();
        if (report == null) {
            UiUtil.showError(this, "Please select a row first.");
            return;
        }
        if (!UiUtil.confirm(this, "Deactivate this user? They will not be able to log in.")) {
            return;
        }
        try {
            adminService.deactivateUser(report.getReportedItemId());
            UiUtil.showInfo(this, "Account deactivated.");
            refresh();
            offerMarkReviewed(report);
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void handleRemoveReview() {
        Report report = getSelectedReport();
        if (report == null) {
            UiUtil.showError(this, "Please select a row first.");
            return;
        }
        if (!UiUtil.confirm(this, "Remove this review? Guests and hosts will no longer see it.")) {
            return;
        }
        try {
            adminService.removeReview(report.getReportedItemId());
            UiUtil.showInfo(this, "Review removed.");
            refresh();
            offerMarkReviewed(report);
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    /** After an action on the item (the table is already refreshed). Skipped when the report is already reviewed. */
    private void offerMarkReviewed(Report report) throws Exception {
        if (report.getReportStatus() == ReportStatus.PENDING
                && UiUtil.confirm(this, "Mark this report as reviewed too?")) {
            adminService.markReportReviewed(report.getReportId());
            UiUtil.showInfo(this, "Report marked as reviewed.");
            refresh();
        }
    }

    private void handleMarkReviewed() {
        Report report = getSelectedReport();
        if (report == null) {
            UiUtil.showError(this, "Please select a row first.");
            return;
        }
        try {
            adminService.markReportReviewed(report.getReportId());
            UiUtil.showInfo(this, "Report marked as reviewed.");
            refresh();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }
}
