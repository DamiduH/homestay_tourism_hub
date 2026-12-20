package lk.homestay.ui.guest;

import lk.homestay.model.Booking;
import lk.homestay.model.Invoice;
import lk.homestay.service.BookingService;
import lk.homestay.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class InvoiceDialog extends JDialog {
    private static final DateTimeFormatter ISSUE_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final BookingService bookingService;
    private boolean loadSucceeded;
    private JButton closeButton;

    public InvoiceDialog(Window owner, int bookingId) {
        super(owner, "Booking Invoice", ModalityType.APPLICATION_MODAL);
        this.bookingService = new BookingService();

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        try {
            Invoice invoice = bookingService.getInvoice(bookingId);
            Booking booking = bookingService.getBooking(bookingId);
            buildUi(invoice, booking);
            pack();
            setResizable(false);
            setLocationRelativeTo(owner);
            this.loadSucceeded = true;
        } catch (Exception ex) {
            this.loadSucceeded = false;
            UiUtil.handle(owner, ex);
            dispose();
        }
    }

    @Override
    public void setVisible(boolean visible) {
        if (visible && !loadSucceeded) {
            return;
        }
        super.setVisible(visible);
    }

    private void buildUi(Invoice invoice, Booking booking) {
        setLayout(new BorderLayout(10, 10));

        JPanel receiptPanel = new JPanel(new GridBagLayout());
        receiptPanel.setBorder(BorderFactory.createEmptyBorder(16, 20, 10, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 16);

        int row = 0;
        addReceiptLine(receiptPanel, gbc, row++, "Invoice number", String.valueOf(invoice.getInvoiceId()), false);
        addReceiptLine(receiptPanel, gbc, row++, "Booking ID", String.valueOf(invoice.getBookingId()), false);
        addReceiptLine(receiptPanel, gbc, row++, "Property", safeText(booking.getPropertyName()), false);
        addReceiptLine(receiptPanel, gbc, row++, "Check-in", formatDate(booking.getCheckInDate()), false);
        addReceiptLine(receiptPanel, gbc, row++, "Check-out", formatDate(booking.getCheckOutDate()), false);
        addReceiptLine(receiptPanel, gbc, row++, "Number of nights", String.valueOf(invoice.getNumberOfNights()), false);
        addReceiptLine(receiptPanel, gbc, row++, "Price per night", formatMoney(invoice.getPricePerNight()), false);

        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        receiptPanel.add(new JSeparator(), gbc);
        gbc.gridwidth = 1;

        addReceiptLine(receiptPanel, gbc, row++, "Total amount", formatMoney(invoice.getTotalAmount()), true);
        addReceiptLine(receiptPanel, gbc, row, "Issued on", formatDateTime(invoice.getIssueDate()), false);

        add(receiptPanel, BorderLayout.CENTER);

        JPanel buttonBarPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());
        buttonBarPanel.add(closeButton);
        add(buttonBarPanel, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(closeButton);
    }

    private void addReceiptLine(JPanel panel, GridBagConstraints gbc, int row,
                                String labelText, String valueText, boolean bold) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.0;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.NONE;
        JLabel leftLabel = new JLabel(labelText + ":");
        if (bold) {
            leftLabel.setFont(leftLabel.getFont().deriveFont(Font.BOLD, 13f));
        }
        panel.add(leftLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.anchor = GridBagConstraints.EAST;
        gbc.fill = GridBagConstraints.NONE;
        JLabel rightLabel = new JLabel(valueText);
        if (bold) {
            rightLabel.setFont(rightLabel.getFont().deriveFont(Font.BOLD, 13f));
        }
        panel.add(rightLabel, gbc);
    }

    private static String formatMoney(BigDecimal amount) {
        return amount == null ? "LKR 0.00" : String.format("LKR %,.2f", amount);
    }

    private static String formatDate(LocalDate date) {
        return date == null ? "" : date.toString();
    }

    private static String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "" : dateTime.format(ISSUE_DATE_FORMAT);
    }

    private static String safeText(String value) {
        return value == null ? "" : value;
    }
}
