package lk.homestay.ui.feedback;

import lk.homestay.model.Review;
import lk.homestay.model.enums.ReportItemType;
import lk.homestay.service.ReviewService;
import lk.homestay.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ReviewListPanel extends JPanel {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final ReviewService reviewService;
    private int propertyId;
    private final JPanel listPanel;

    public ReviewListPanel(ReviewService reviewService) {
        this(reviewService, 0);
    }

    public ReviewListPanel(ReviewService reviewService, int propertyId) {
        this.reviewService = reviewService;
        this.propertyId = propertyId;
        setLayout(new BorderLayout());

        listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JScrollPane scrollPane = new JScrollPane(listPanel);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);

        if (this.propertyId > 0) {
            refresh();
        }
    }

    public void setPropertyId(int propertyId) {
        this.propertyId = propertyId;
        refresh();
    }

    public void refresh() {
        listPanel.removeAll();
        if (propertyId <= 0 || reviewService == null) {
            listPanel.add(new JLabel("No reviews yet."));
            revalidateAndRepaint();
            return;
        }

        try {
            List<Review> reviews = reviewService.getVisibleReviews(propertyId);
            if (reviews == null || reviews.isEmpty()) {
                listPanel.add(new JLabel("No reviews yet."));
            } else {
                for (Review r : reviews) {
                    listPanel.add(buildReviewCard(r));
                    listPanel.add(Box.createVerticalStrut(8));
                }
            }
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }

        revalidateAndRepaint();
    }

    private JPanel buildReviewCard(Review r) {
        JPanel card = new JPanel(new BorderLayout(6, 6));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        String guestName = (r.getGuestName() != null && !r.getGuestName().trim().isEmpty())
                ? r.getGuestName().trim() : "Guest #" + r.getGuestId();
        String dateText = (r.getReviewDate() != null) ? r.getReviewDate().format(DATE_FMT) : "";
        String headerText = formatStars(r.getRating()) + " " + r.getRating() + "/5  |  " + guestName;

        JPanel topPanel = new JPanel(new BorderLayout(6, 0));
        JLabel titleLbl = new JLabel(headerText);
        titleLbl.setFont(titleLbl.getFont().deriveFont(Font.BOLD));
        topPanel.add(titleLbl, BorderLayout.WEST);

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        if (!dateText.isEmpty()) {
            rightPanel.add(new JLabel(dateText));
        }
        JButton reportBtn = new JButton("Report");
        reportBtn.addActionListener(e -> onReportReview(r.getReviewId()));
        rightPanel.add(reportBtn);
        topPanel.add(rightPanel, BorderLayout.EAST);

        card.add(topPanel, BorderLayout.NORTH);

        JPanel bodyPanel = new JPanel();
        bodyPanel.setLayout(new BoxLayout(bodyPanel, BoxLayout.Y_AXIS));

        JTextArea commentArea = new JTextArea(r.getComment() != null ? r.getComment() : "");
        commentArea.setEditable(false);
        commentArea.setOpaque(false);
        commentArea.setLineWrap(true);
        commentArea.setWrapStyleWord(true);
        commentArea.setFont(new JLabel().getFont());
        commentArea.setAlignmentX(Component.LEFT_ALIGNMENT);
        bodyPanel.add(commentArea);

        if (r.getHostResponse() != null && !r.getHostResponse().trim().isEmpty()) {
            bodyPanel.add(Box.createVerticalStrut(4));
            JTextArea replyArea = new JTextArea("    Host response: " + r.getHostResponse().trim());
            replyArea.setEditable(false);
            replyArea.setOpaque(false);
            replyArea.setLineWrap(true);
            replyArea.setWrapStyleWord(true);
            replyArea.setFont(new JLabel().getFont().deriveFont(Font.ITALIC));
            replyArea.setAlignmentX(Component.LEFT_ALIGNMENT);
            bodyPanel.add(replyArea);
        }

        card.add(bodyPanel, BorderLayout.CENTER);
        card.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, card.getPreferredSize().height + 12));
        return card;
    }

    private void onReportReview(int reviewId) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        ReportDialog dialog = new ReportDialog(owner, ReportItemType.REVIEW, reviewId);
        dialog.setVisible(true);
    }

    private String formatStars(int rating) {
        int clamped = Math.max(0, Math.min(5, rating));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < clamped; i++) {
            sb.append("★");
        }
        for (int i = clamped; i < 5; i++) {
            sb.append("☆");
        }
        return sb.toString();
    }

    private void revalidateAndRepaint() {
        listPanel.revalidate();
        listPanel.repaint();
    }
}