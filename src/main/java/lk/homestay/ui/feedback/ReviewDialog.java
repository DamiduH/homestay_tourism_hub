package lk.homestay.ui.feedback;

import lk.homestay.model.Booking;
import lk.homestay.service.ReviewService;
import lk.homestay.ui.UiUtil;
import lk.homestay.util.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.WindowConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.lang.reflect.Method;

public class ReviewDialog extends JDialog {

    private final ReviewService reviewService;
    private final Booking booking;

    private final JRadioButton[] ratingButtons = new JRadioButton[5];
    private ButtonGroup ratingGroup;
    private JTextArea commentArea;
    private JLabel counterLabel;
    private boolean submitted = false;

    public ReviewDialog(Window owner, Booking booking) {
        this(owner, new ReviewService(null, null), booking);
    }

    public ReviewDialog(Window owner, ReviewService reviewService, Booking booking) {
        super(owner, "Leave a Review", ModalityType.APPLICATION_MODAL);
        this.reviewService = reviewService;
        this.booking = booking;
        initComponents();
        pack();
        setMinimumSize(new Dimension(460, 340));
        setLocationRelativeTo(owner);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
    }

    private void initComponents() {
        setLayout(new BorderLayout(10, 10));

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createEmptyBorder(12, 14, 6, 14));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        String propText = resolvePropertyLine(booking);
        String stayText = resolveStayDatesLine(booking);

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        formPanel.add(new JLabel("Property: " + propText), gbc);

        gbc.gridy = 1;
        formPanel.add(new JLabel("Stay dates: " + stayText), gbc);

        gbc.gridy = 2;
        gbc.gridwidth = 1;
        formPanel.add(new JLabel("Rating:"), gbc);

        JPanel ratingPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        ratingGroup = new ButtonGroup();
        for (int i = 0; i < 5; i++) {
            int val = i + 1;
            JRadioButton rb = new JRadioButton(String.valueOf(val));
            rb.setActionCommand(String.valueOf(val));
            ratingButtons[i] = rb;
            ratingGroup.add(rb);
            ratingPanel.add(rb);
        }
        ratingGroup.clearSelection();

        gbc.gridx = 1;
        formPanel.add(ratingPanel, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        formPanel.add(new JLabel("Comment:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        commentArea = new JTextArea(5, 30);
        commentArea.setLineWrap(true);
        commentArea.setWrapStyleWord(true);
        formPanel.add(new JScrollPane(commentArea), gbc);

        counterLabel = new JLabel("0/" + ReviewService.MAX_TEXT);
        commentArea.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { updateCounter(); }
            @Override
            public void removeUpdate(DocumentEvent e) { updateCounter(); }
            @Override
            public void changedUpdate(DocumentEvent e) { updateCounter(); }
        });

        gbc.gridy = 4;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.EAST;
        formPanel.add(counterLabel, gbc);

        add(formPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        JButton submitButton = new JButton("Submit review");
        JButton cancelButton = new JButton("Cancel");

        submitButton.addActionListener(e -> onSubmit());
        cancelButton.addActionListener(e -> dispose());

        buttonPanel.add(submitButton);
        buttonPanel.add(cancelButton);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    private void updateCounter() {
        int len = commentArea.getText() != null ? commentArea.getText().length() : 0;
        counterLabel.setText(len + "/" + ReviewService.MAX_TEXT);
    }

    private int getSelectedRating() {
        if (ratingGroup == null || ratingGroup.getSelection() == null) {
            return 0;
        }
        try {
            return Integer.parseInt(ratingGroup.getSelection().getActionCommand());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void onSubmit() {
        if (booking == null) {
            UiUtil.showError(this, "Booking not found.");
            return;
        }
        try {
            int rating = getSelectedRating();
            reviewService.leaveReview(booking.getBookingId(), rating, commentArea.getText());
            submitted = true;
            UiUtil.showInfo(this, "Thank you. Your review has been posted.");
            dispose();
        } catch (ValidationException ex) {
            UiUtil.handle(this, ex);
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    public boolean isSubmitted() {
        return submitted;
    }

    private String resolvePropertyLine(Booking b) {
        if (b == null) return "-";
        String name = invokeStringGetter(b, "getPropertyName");
        if (name != null && !name.trim().isEmpty()) {
            return name.trim();
        }
        return "Property #" + b.getPropertyId();
    }

    private String resolveStayDatesLine(Booking b) {
        if (b == null) return "-";
        Object in = invokeObjectGetter(b, "getCheckInDate", "getCheckIn");
        Object out = invokeObjectGetter(b, "getCheckOutDate", "getCheckOut");
        if (in != null && out != null) {
            return in.toString() + " to " + out.toString();
        }
        return "Booking #" + b.getBookingId();
    }

    private String invokeStringGetter(Object target, String... names) {
        Object val = invokeObjectGetter(target, names);
        return val != null ? val.toString() : null;
    }

    private Object invokeObjectGetter(Object target, String... names) {
        for (String name : names) {
            try {
                Method m = target.getClass().getMethod(name);
                return m.invoke(target);
            } catch (Exception ignored) {
            }
        }
        return null;
    }
}