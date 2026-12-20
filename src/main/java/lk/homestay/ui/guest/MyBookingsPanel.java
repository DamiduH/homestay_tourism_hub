package lk.homestay.ui.guest;

import lk.homestay.dao.impl.MySqlBookingDAO;
import lk.homestay.dao.impl.MySqlPropertyDAO;
import lk.homestay.model.Booking;
import lk.homestay.model.enums.BookingStatus;
import lk.homestay.service.BookingService;
import lk.homestay.service.ReviewService;
import lk.homestay.ui.UiUtil;
import lk.homestay.ui.feedback.ReviewDialog;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MyBookingsPanel extends JPanel {
    private final BookingService bookingService;
    private final ReviewService reviewService;
    private final DefaultTableModel bookingsTableModel;
    private final JTable bookingsTable;
    private final JButton viewInvoiceButton;
    private final JButton cancelBookingButton;
    private final JButton leaveReviewButton;
    private final JButton refreshButton;

    private List<Booking> loadedBookings;

    public MyBookingsPanel() {
        this.bookingService = new BookingService();
        this.reviewService = new ReviewService(new MySqlBookingDAO(), new MySqlPropertyDAO());
        this.loadedBookings = new ArrayList<>();

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        bookingsTableModel = new DefaultTableModel(
                new Object[]{"ID", "Booking ID", "Property", "Check-in", "Check-out", "Guests", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        bookingsTable = new JTable(bookingsTableModel);
        bookingsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        bookingsTable.setRowHeight(24);
        bookingsTable.getTableHeader().setReorderingAllowed(false);
        bookingsTable.removeColumn(bookingsTable.getColumnModel().getColumn(0));
        bookingsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateButtonStates();
            }
        });

        add(new JScrollPane(bookingsTable), BorderLayout.CENTER);

        JPanel buttonBarPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        viewInvoiceButton = new JButton("View invoice");
        viewInvoiceButton.addActionListener(e -> handleViewInvoice());

        cancelBookingButton = new JButton("Cancel booking");
        cancelBookingButton.addActionListener(e -> handleCancelBooking());

        leaveReviewButton = new JButton("Leave review");
        leaveReviewButton.addActionListener(e -> handleLeaveReview());

        refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(e -> refresh());

        buttonBarPanel.add(viewInvoiceButton);
        buttonBarPanel.add(cancelBookingButton);
        buttonBarPanel.add(leaveReviewButton);
        buttonBarPanel.add(refreshButton);

        add(buttonBarPanel, BorderLayout.SOUTH);
    }

    public void refresh() {
        try {
            loadedBookings = bookingService.getMyBookingHistory();
            bookingsTableModel.setRowCount(0);

            for (Booking booking : loadedBookings) {
                bookingsTableModel.addRow(new Object[]{
                        booking.getBookingId(),
                        booking.getBookingId(),
                        safeText(booking.getPropertyName()),
                        formatDate(booking.getCheckInDate()),
                        formatDate(booking.getCheckOutDate()),
                        booking.getNumberOfGuests(),
                        formatStatus(booking.getBookingStatus())
                });
            }
            updateButtonStates();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void updateButtonStates() {
        int viewRow = bookingsTable.getSelectedRow();
        if (viewRow == -1) {
            viewInvoiceButton.setEnabled(true);
            cancelBookingButton.setEnabled(true);
            leaveReviewButton.setEnabled(true);
            return;
        }

        int modelRow = bookingsTable.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= loadedBookings.size()) {
            return;
        }

        Booking selected = loadedBookings.get(modelRow);
        BookingStatus status = selected.getBookingStatus();
        viewInvoiceButton.setEnabled(true);
        cancelBookingButton.setEnabled(status == BookingStatus.CONFIRMED);
        leaveReviewButton.setEnabled(
                status == BookingStatus.COMPLETED && reviewService.canReview(selected.getBookingId())
        );
    }

    private void handleViewInvoice() {
        Integer bookingId = getSelectedBookingId();
        if (bookingId == null) {
            UiUtil.showError(this, "Please select a booking first.");
            return;
        }
        try {
            Window owner = SwingUtilities.getWindowAncestor(this);
            new InvoiceDialog(owner, bookingId).setVisible(true);
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void handleCancelBooking() {
        Integer bookingId = getSelectedBookingId();
        if (bookingId == null) {
            UiUtil.showError(this, "Please select a booking first.");
            return;
        }
        try {
            if (!UiUtil.confirm(this, "Cancel booking " + bookingId + "?")) {
                return;
            }
            String reason = JOptionPane.showInputDialog(this, "Reason for cancelling:");
            if (reason == null) {
                return;
            }
            bookingService.cancelAsGuest(bookingId, reason);
            UiUtil.showInfo(this, "Booking cancelled.");
            refresh();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void handleLeaveReview() {
        Integer bookingId = getSelectedBookingId();
        if (bookingId == null) {
            UiUtil.showError(this, "Please select a booking first.");
            return;
        }
        try {
            Booking booking = bookingService.getBooking(bookingId);
            Window owner = SwingUtilities.getWindowAncestor(this);
            new ReviewDialog(owner, reviewService, booking).setVisible(true);
            refresh();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private Integer getSelectedBookingId() {
        int viewRow = bookingsTable.getSelectedRow();
        if (viewRow == -1) {
            return null;
        }
        int modelRow = bookingsTable.convertRowIndexToModel(viewRow);
        return ((Number) bookingsTableModel.getValueAt(modelRow, 0)).intValue();
    }

    private static String formatDate(LocalDate date) {
        return date == null ? "" : date.toString();
    }

    private static String formatStatus(BookingStatus status) {
        if (status == null) {
            return "";
        }
        String lower = status.name().toLowerCase();
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    private static String safeText(String value) {
        return value == null ? "" : value;
    }
}
