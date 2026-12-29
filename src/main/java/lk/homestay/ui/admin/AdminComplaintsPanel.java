package lk.homestay.ui.admin;

import lk.homestay.model.Complaint;
import lk.homestay.model.enums.ComplaintStatus;
import lk.homestay.service.AdminService;
import lk.homestay.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Complaints (US25) and resolving them with details (US29). */
public class AdminComplaintsPanel extends JPanel {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final String[] COLUMNS =
            {"ID", "Complaint ID", "Complainant", "Email", "Category", "Submitted", "Status"};

    private final AdminService adminService = new AdminService();
    private final JComboBox<String> filterCombo = new JComboBox<>(new String[]{"All", "Open", "Resolved"});
    private final JTextArea descriptionArea = new JTextArea(4, 40);
    private final JTextArea resolutionArea = new JTextArea(4, 40);
    private final JLabel resolutionLabel = new JLabel("Resolution details");
    private final JButton resolveButton = new JButton("Mark as resolved");
    private final JButton refreshButton = new JButton("Refresh");
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    private List<Complaint> complaints = new ArrayList<>(); // same order as the table rows

    public AdminComplaintsPanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterBar.add(new JLabel("Show:"));
        filterBar.add(filterCombo);
        add(filterBar, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.removeColumn(table.getColumnModel().getColumn(0)); // the id stays in the model, column 0

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(table), buildDetailsPanel());
        split.setResizeWeight(0.6);
        add(split, BorderLayout.CENTER);

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttonBar.add(resolveButton);
        buttonBar.add(refreshButton);
        add(buttonBar, BorderLayout.SOUTH);

        filterCombo.addActionListener(e -> refresh());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelectedComplaint();
            }
        });
        resolveButton.addActionListener(e -> handleResolve());
        refreshButton.addActionListener(e -> refresh());
        showSelectedComplaint();
    }

    private JPanel buildDetailsPanel() {
        descriptionArea.setEditable(false);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        resolutionArea.setLineWrap(true);
        resolutionArea.setWrapStyleWord(true);

        JPanel descriptionPanel = new JPanel(new BorderLayout(0, 4));
        descriptionPanel.add(new JLabel("Description"), BorderLayout.NORTH);
        descriptionPanel.add(new JScrollPane(descriptionArea), BorderLayout.CENTER);

        JPanel resolutionPanel = new JPanel(new BorderLayout(0, 4));
        resolutionPanel.add(resolutionLabel, BorderLayout.NORTH);
        resolutionPanel.add(new JScrollPane(resolutionArea), BorderLayout.CENTER);

        JPanel panel = new JPanel(new GridLayout(1, 2, 12, 0));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        panel.add(descriptionPanel);
        panel.add(resolutionPanel);
        return panel;
    }

    public void refresh() {
        try {
            complaints = adminService.getComplaints(getFilter());
        } catch (Exception ex) {
            complaints = new ArrayList<>();
            UiUtil.handle(this, ex);
        }
        tableModel.setRowCount(0);
        for (Complaint complaint : complaints) {
            tableModel.addRow(new Object[]{
                    complaint.getComplaintId(),
                    complaint.getComplaintId(),
                    complaint.getSubmittedByName(),
                    complaint.getSubmittedByEmail(),
                    complaint.getCategory(),
                    complaint.getSubmissionDate() == null ? "" : complaint.getSubmissionDate().format(DATE_FMT),
                    complaint.getComplaintStatus() == ComplaintStatus.OPEN ? "Open" : "Resolved"
            });
        }
        showSelectedComplaint();
    }

    /** null means All. */
    private ComplaintStatus getFilter() {
        return switch ((String) filterCombo.getSelectedItem()) {
            case "Open" -> ComplaintStatus.OPEN;
            case "Resolved" -> ComplaintStatus.RESOLVED;
            default -> null;
        };
    }

    private Complaint getSelectedComplaint() {
        int row = table.getSelectedRow();
        return row < 0 || row >= complaints.size() ? null : complaints.get(row);
    }

    /** Open complaints can be typed into; resolved ones show their details and date, read-only. */
    private void showSelectedComplaint() {
        Complaint complaint = getSelectedComplaint();
        boolean open = complaint != null && complaint.getComplaintStatus() == ComplaintStatus.OPEN;
        boolean resolved = complaint != null && !open;

        descriptionArea.setText(complaint == null ? "" : complaint.getDescription());
        descriptionArea.setCaretPosition(0);
        resolutionArea.setText(resolved ? complaint.getResolutionDetails() : "");
        resolutionArea.setCaretPosition(0);
        resolutionArea.setEditable(open);
        resolutionLabel.setText(resolved && complaint.getResolutionDate() != null
                ? "Resolution details (resolved on " + complaint.getResolutionDate().format(DATE_FMT) + ")"
                : "Resolution details");
        resolveButton.setEnabled(open);
    }

    private void handleResolve() {
        Complaint complaint = getSelectedComplaint();
        if (complaint == null) {
            UiUtil.showError(this, "Please select a row first.");
            return;
        }
        if (!UiUtil.confirm(this, "Mark this complaint as resolved?")) {
            return;
        }
        try {
            adminService.resolveComplaint(complaint.getComplaintId(), resolutionArea.getText());
            UiUtil.showInfo(this, "Complaint resolved.");
            refresh();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }
}
