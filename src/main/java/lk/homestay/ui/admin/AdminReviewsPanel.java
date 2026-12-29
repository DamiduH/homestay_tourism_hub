package lk.homestay.ui.admin;

import lk.homestay.model.Review;
import lk.homestay.model.enums.ReviewVisibility;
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

/** All reviews, visible and hidden, with removal (US27). Removing a review hides it. */
public class AdminReviewsPanel extends JPanel {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final int COMMENT_PREVIEW_LENGTH = 60;
    private static final int COL_ID = 0;
    private static final int COL_VISIBILITY = 7;
    private static final String[] COLUMNS =
            {"ID", "Review ID", "Property", "Guest", "Rating", "Comment", "Date", "Visibility"};

    private final AdminService adminService = new AdminService();
    private final JComboBox<String> filterCombo = new JComboBox<>(new String[]{"All", "Visible", "Hidden"});
    private final JButton removeButton = new JButton("Remove review");
    private final JButton refreshButton = new JButton("Refresh");
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    private List<Review> reviews = new ArrayList<>();

    public AdminReviewsPanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterBar.add(new JLabel("Show:"));
        filterBar.add(filterCombo);
        add(filterBar, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.removeColumn(table.getColumnModel().getColumn(COL_ID)); // the id stays in the model
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttonBar.add(removeButton);
        buttonBar.add(refreshButton);
        add(buttonBar, BorderLayout.SOUTH);

        filterCombo.addActionListener(e -> showReviews());
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        removeButton.addActionListener(e -> handleRemove());
        refreshButton.addActionListener(e -> refresh());
    }

    public void refresh() {
        try {
            reviews = adminService.getAllReviews();
        } catch (Exception ex) {
            reviews = new ArrayList<>();
            UiUtil.handle(this, ex);
        }
        showReviews();
    }

    /** Fills the table from the loaded list, using the filter. */
    private void showReviews() {
        String filter = (String) filterCombo.getSelectedItem();
        tableModel.setRowCount(0);
        for (Review review : reviews) {
            String visibility = review.getVisibilityStatus() == ReviewVisibility.VISIBLE ? "Visible" : "Hidden";
            if ("All".equals(filter) || visibility.equals(filter)) {
                tableModel.addRow(new Object[]{
                        review.getReviewId(),
                        review.getReviewId(),
                        review.getPropertyName(),
                        review.getGuestName(),
                        review.getRating(),
                        previewComment(review.getComment()),
                        review.getReviewDate() == null ? "" : review.getReviewDate().format(DATE_FMT),
                        visibility
                });
            }
        }
        updateButtons();
    }

    private static String previewComment(String comment) {
        if (comment == null || comment.length() <= COMMENT_PREVIEW_LENGTH) {
            return comment;
        }
        return comment.substring(0, COMMENT_PREVIEW_LENGTH);
    }

    private void updateButtons() {
        int row = table.getSelectedRow();
        removeButton.setEnabled(row >= 0 && "Visible".equals(tableModel.getValueAt(row, COL_VISIBILITY)));
    }

    private void handleRemove() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiUtil.showError(this, "Please select a row first.");
            return;
        }
        if (!UiUtil.confirm(this, "Remove this review? Guests and hosts will no longer see it.")) {
            return;
        }
        try {
            adminService.removeReview((Integer) tableModel.getValueAt(row, COL_ID));
            UiUtil.showInfo(this, "Review removed.");
            refresh();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }
}
