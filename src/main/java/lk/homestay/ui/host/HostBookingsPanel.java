package lk.homestay.ui.host;

import lk.homestay.model.Booking;
import lk.homestay.service.BookingService;
import lk.homestay.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Host bookings (US16, US17, US19): Upcoming and Completed lists, and cancel with a reason.
 * All booking rules live in BookingService; this panel only calls it.
 */
public class HostBookingsPanel extends JPanel {
    private static final int COL_ID = 0;

    private final BookingService bookingService = new BookingService();
    private final JToggleButton upcomingToggle = new JToggleButton("Upcoming", true);
    private final JToggleButton completedToggle = new JToggleButton("Completed");
    private final JButton cancelButton = new JButton("Cancel booking");
    private final JButton refreshButton = new JButton("Refresh");
    private final JLabel emptyStateLabel = new JLabel(" ");
    private final DefaultTableModel tableModel;
    private final JTable bookingsTable;

    private List<Booking> currentBookings = new ArrayList<>();

    public HostBookingsPanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        ButtonGroup group = new ButtonGroup();
        group.add(upcomingToggle);
        group.add(completedToggle);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.add(upcomingToggle);
        bar.add(completedToggle);
        bar.add(cancelButton);
        bar.add(refreshButton);

        JPanel top = new JPanel(new BorderLayout());
        top.add(bar, BorderLayout.NORTH);
        emptyStateLabel.setBorder(BorderFactory.createEmptyBorder(8, 4, 2, 4));
        top.add(emptyStateLabel, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        String[] columns = {"ID", "Booking ID", "Property", "Guest", "Guest phone", "Check-in", "Check-out", "Guests"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        bookingsTable = new JTable(tableModel);
        bookingsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        bookingsTable.setRowHeight(24);
        TableColumnModel cm = bookingsTable.getColumnModel();
        cm.getColumn(COL_ID).setMinWidth(0);
        cm.getColumn(COL_ID).setMaxWidth(0);
        cm.getColumn(COL_ID).setPreferredWidth(0);
        add(new JScrollPane(bookingsTable), BorderLayout.CENTER);

        upcomingToggle.addActionListener(e -> refresh());
        completedToggle.addActionListener(e -> refresh());
        cancelButton.addActionListener(e -> handleCancel());
        refreshButton.addActionListener(e -> refresh());
    }

    public void refresh() {
        boolean upcoming = upcomingToggle.isSelected();
        cancelButton.setEnabled(upcoming);
        tableModel.setRowCount(0);
        currentBookings = new ArrayList<>();
        try {
            List<Booking> list = upcoming
                    ? bookingService.getHostUpcomingBookings()
                    : bookingService.getHostCompletedBookings();
            if (list != null) {
                currentBookings = list;
            }
            for (Booking b : currentBookings) {
                tableModel.addRow(new Object[]{
                        b.getBookingId(),
                        b.getBookingId(),
                        b.getPropertyName(),
                        b.getGuestName(),
                        b.getGuestPhone(),
                        b.getCheckInDate(),
                        b.getCheckOutDate(),
                        b.getNumberOfGuests()
                });
            }
            if (currentBookings.isEmpty()) {
                emptyStateLabel.setText(upcoming ? "No upcoming bookings." : "No completed bookings.");
            } else {
                emptyStateLabel.setText(" ");
            }
        } catch (Exception ex) {
            emptyStateLabel.setText(" ");
            UiUtil.handle(this, ex);
        }
    }

    private void handleCancel() {
        int row = bookingsTable.getSelectedRow();
        if (row < 0) {
            UiUtil.showInfo(this, "Please select a booking first.");
            return;
        }
        int modelRow = bookingsTable.convertRowIndexToModel(row);
        int bookingId = (Integer) tableModel.getValueAt(modelRow, COL_ID);
        Booking booking = currentBookings.stream()
                .filter(b -> b.getBookingId() == bookingId)
                .findFirst()
                .orElse(null);
        String guest = booking != null && booking.getGuestName() != null ? booking.getGuestName() : "the guest";
        try {
            if (!UiUtil.confirm(this, "Cancel booking " + bookingId + " for " + guest + "?")) {
                return;
            }
            String reason = JOptionPane.showInputDialog(this, "Reason for cancelling:");
            if (reason == null) {
                return;
            }
            bookingService.cancelAsHost(bookingId, reason);
            UiUtil.showInfo(this, "Booking cancelled.");
            refresh();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }
}
