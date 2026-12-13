package lk.homestay.ui.feedback;

import lk.homestay.model.Review;
import lk.homestay.service.ReviewService;
import lk.homestay.ui.UiUtil;
import lk.homestay.util.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class HostReviewsPanel extends JPanel {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final ReviewService reviewService;
    private final List<Review> reviews = new ArrayList<>();

    private DefaultTableModel tableModel;
    private JTable table;
    private JTextArea responseArea;
    private JLabel emptyLabel;

    public HostReviewsPanel(ReviewService reviewService) {
        this.reviewService = reviewService;
        initComponents();
        refresh();
    }

    private void initComponents() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        String[] cols = {"ID", "Property", "Guest", "Rating", "Comment", "Date", "Responded"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        // Hide ID column (index 0)
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);
        table.getColumnModel().getColumn(0).setPreferredWidth(0);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onSelectRow();
            }
        });

        emptyLabel = new JLabel("No reviews on your properties yet.");
        emptyLabel.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        emptyLabel.setVisible(false);

        JPanel tableWrapper = new JPanel(new BorderLayout());
        tableWrapper.add(emptyLabel, BorderLayout.NORTH);
        tableWrapper.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel replyPanel = new JPanel(new BorderLayout(6, 6));
        replyPanel.setBorder(BorderFactory.createEmptyBorder(6, 4, 4, 4));
        replyPanel.add(new JLabel("Your response"), BorderLayout.NORTH);

        responseArea = new JTextArea(4, 30);
        responseArea.setLineWrap(true);
        responseArea.setWrapStyleWord(true);
        replyPanel.add(new JScrollPane(responseArea), BorderLayout.CENTER);

        JButton saveBtn = new JButton("Save response");
        saveBtn.addActionListener(e -> onSaveResponse());
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnRow.add(saveBtn);
        replyPanel.add(btnRow, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableWrapper, replyPanel);
        split.setResizeWeight(0.6);
        add(split, BorderLayout.CENTER);
    }

    public void refresh() {
        reviews.clear();
        tableModel.setRowCount(0);
        responseArea.setText("");

        if (reviewService == null) {
            return;
        }

        try {
            List<Review> list = reviewService.getReviewsForMyProperties();
            if (list != null) {
                reviews.addAll(list);
            }

            emptyLabel.setVisible(reviews.isEmpty());

            for (Review r : reviews) {
                String prop = (r.getPropertyName() != null && !r.getPropertyName().trim().isEmpty())
                        ? r.getPropertyName().trim() : "Property #" + r.getPropertyId();
                String guest = (r.getGuestName() != null && !r.getGuestName().trim().isEmpty())
                        ? r.getGuestName().trim() : "Guest #" + r.getGuestId();
                String dateStr = (r.getReviewDate() != null) ? r.getReviewDate().format(DATE_FMT) : "";
                String responded = (r.getHostResponse() != null && !r.getHostResponse().trim().isEmpty())
                        ? "Yes" : "No";

                tableModel.addRow(new Object[]{
                        r.getReviewId(),
                        prop,
                        guest,
                        r.getRating(),
                        r.getComment(),
                        dateStr,
                        responded
                });
            }

            if (!reviews.isEmpty()) {
                table.setRowSelectionInterval(0, 0);
            }
        } catch (ValidationException ex) {
            UiUtil.handle(this, ex);
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void onSelectRow() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= reviews.size()) {
            responseArea.setText("");
            return;
        }
        Review r = reviews.get(row);
        responseArea.setText(r.getHostResponse() != null ? r.getHostResponse() : "");
    }

    private void onSaveResponse() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= reviews.size()) {
            UiUtil.showError(this, "Please select a review first.");
            return;
        }
        Review selected = reviews.get(row);
        try {
            reviewService.respondToReview(selected.getReviewId(), responseArea.getText());
            UiUtil.showInfo(this, "Response saved.");
            refresh();
        } catch (ValidationException ex) {
            UiUtil.handle(this, ex);
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }
}