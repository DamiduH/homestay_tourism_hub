package lk.homestay.ui.guest;

import lk.homestay.model.Booking;
import lk.homestay.model.Property;
import lk.homestay.service.BookingService;
import lk.homestay.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.math.BigDecimal;
import java.time.LocalDate;

public class BookingDialog extends JDialog {
    private final BookingService bookingService;
    private final Property property;
    private final JTextField checkInField;
    private final JTextField checkOutField;
    private final JSpinner guestsSpinner;
    private final JButton confirmButton;
    private final JButton cancelButton;

    public BookingDialog(Window owner, Property property) {
        super(owner, "Book Property", ModalityType.APPLICATION_MODAL);
        this.bookingService = new BookingService();
        this.property = property;

        setLayout(new BorderLayout(10, 10));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createEmptyBorder(14, 16, 8, 16));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;

        addReadOnlyRow(formPanel, gbc, 0, "Property:", safeText(property.getPropertyName()));
        addReadOnlyRow(formPanel, gbc, 1, "Price per night:", formatMoney(property.getPricePerNight()));
        addReadOnlyRow(formPanel, gbc, 2, "Maximum guests:", String.valueOf(property.getMaximumGuests()));

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        formPanel.add(new JLabel("Check-in date (yyyy-MM-dd):"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        checkInField = new JTextField(16);
        checkInField.setToolTipText("yyyy-MM-dd");
        formPanel.add(checkInField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        formPanel.add(new JLabel("Check-out date (yyyy-MM-dd):"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        checkOutField = new JTextField(16);
        checkOutField.setToolTipText("yyyy-MM-dd");
        formPanel.add(checkOutField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        formPanel.add(new JLabel("Number of guests:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        guestsSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 20, 1));
        formPanel.add(guestsSpinner, gbc);

        add(formPanel, BorderLayout.CENTER);

        JPanel buttonBarPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        confirmButton = new JButton("Confirm booking");
        confirmButton.addActionListener(e -> handleConfirm());

        cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(e -> dispose());

        buttonBarPanel.add(confirmButton);
        buttonBarPanel.add(cancelButton);
        add(buttonBarPanel, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(confirmButton);
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private void addReadOnlyRow(JPanel panel, GridBagConstraints gbc, int row, String labelText, String valueText) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        JLabel keyLabel = new JLabel(labelText);
        keyLabel.setFont(keyLabel.getFont().deriveFont(Font.BOLD));
        panel.add(keyLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(new JLabel(valueText), gbc);
    }

    private void handleConfirm() {
        confirmButton.setEnabled(false);
        try {
            LocalDate checkIn = UiUtil.parseDate(checkInField.getText());
            LocalDate checkOut = UiUtil.parseDate(checkOutField.getText());
            int guests = ((Number) guestsSpinner.getValue()).intValue();

            Booking booking = bookingService.createBooking(property.getPropertyId(), checkIn, checkOut, guests);
            UiUtil.showInfo(this, "Booking confirmed. Your booking ID is " + booking.getBookingId() + ".");
            new InvoiceDialog(getOwner(), booking.getBookingId()).setVisible(true);
            dispose();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        } finally {
            confirmButton.setEnabled(true);
        }
    }

    private static String formatMoney(BigDecimal amount) {
        return amount == null ? "LKR 0.00" : String.format("LKR %,.2f", amount);
    }

    private static String safeText(String value) {
        return value == null ? "" : value;
    }
}
