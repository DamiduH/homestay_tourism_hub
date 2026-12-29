package lk.homestay.ui.admin;

import lk.homestay.model.Facility;
import lk.homestay.model.Property;
import lk.homestay.model.PropertyPhoto;
import lk.homestay.model.enums.PropertyStatus;
import lk.homestay.service.AdminService;
import lk.homestay.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** All active listings (US28), with details and removal (US24). */
public class AdminListingsPanel extends JPanel {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final int COL_ID = 0;
    private static final int COL_NAME = 2;
    private static final String[] COLUMNS =
            {"ID", "Property ID", "Name", "Location", "Price per night", "Max guests", "Host", "Host phone"};

    private final AdminService adminService = new AdminService();
    private final JButton detailsButton = new JButton("View details");
    private final JButton removeButton = new JButton("Remove listing");
    private final JButton refreshButton = new JButton("Refresh");
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    public AdminListingsPanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.removeColumn(table.getColumnModel().getColumn(COL_ID)); // the id stays in the model
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttonBar.add(detailsButton);
        buttonBar.add(removeButton);
        buttonBar.add(refreshButton);
        add(buttonBar, BorderLayout.SOUTH);

        detailsButton.addActionListener(e -> handleViewDetails());
        removeButton.addActionListener(e -> handleRemove());
        refreshButton.addActionListener(e -> refresh());
    }

    public void refresh() {
        tableModel.setRowCount(0);
        try {
            for (Property property : adminService.getActiveListings()) {
                tableModel.addRow(new Object[]{
                        property.getPropertyId(),
                        property.getPropertyId(),
                        property.getPropertyName(),
                        property.getLocation(),
                        formatPrice(property.getPricePerNight()),
                        property.getMaximumGuests(),
                        property.getHostName(),
                        property.getHostPhone()
                });
            }
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void handleViewDetails() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiUtil.showError(this, "Please select a row first.");
            return;
        }
        try {
            showDetails(adminService.getListingDetails((Integer) tableModel.getValueAt(row, COL_ID)));
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void handleRemove() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiUtil.showError(this, "Please select a row first.");
            return;
        }
        String name = (String) tableModel.getValueAt(row, COL_NAME);
        int propertyId = (Integer) tableModel.getValueAt(row, COL_ID);
        try {
            int confirmed = adminService.countConfirmedBookings(propertyId);
            String warning = confirmed > 0
                    ? "\nWarning: this listing has " + confirmed + " confirmed booking(s)."
                    : "";
            if (!UiUtil.confirm(this, "Remove " + name + "? Guests will no longer see it." + warning)) {
                return;
            }
            adminService.removeListing(propertyId);
            UiUtil.showInfo(this, "Listing removed.");
            refresh();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void showDetails(Property property) {
        JTextArea area = new JTextArea(buildDetailsText(property), 20, 55);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setCaretPosition(0);
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Property details", JOptionPane.PLAIN_MESSAGE);
    }

    private static String buildDetailsText(Property property) {
        StringBuilder text = new StringBuilder();
        addLine(text, "Property ID", property.getPropertyId());
        addLine(text, "Name", property.getPropertyName());
        addLine(text, "Location", property.getLocation());
        addLine(text, "Description", property.getDescription());
        addLine(text, "Contact", property.getContactInformation());
        addLine(text, "Price per night", formatPrice(property.getPricePerNight()));
        addLine(text, "Max guests", property.getMaximumGuests());
        addLine(text, "Status", property.getActiveStatus() == PropertyStatus.ACTIVE ? "Active" : "Inactive");
        addLine(text, "Added", property.getCreatedAt() == null ? null : property.getCreatedAt().format(DATE_FMT));
        addLine(text, "Host", property.getHostName());
        addLine(text, "Host phone", property.getHostPhone());
        addList(text, "Facilities", property.getFacilities().stream().map(Facility::getFacilityName).toList());
        addList(text, "Photos", property.getPhotos().stream().map(PropertyPhoto::getPhotoUrl).toList());
        return text.toString();
    }

    private static void addLine(StringBuilder text, String label, Object value) {
        text.append(label).append(": ").append(value == null ? "-" : value).append('\n');
    }

    private static void addList(StringBuilder text, String label, List<String> items) {
        text.append('\n').append(label).append(":\n");
        if (items.isEmpty()) {
            text.append("  None\n");
        }
        for (String item : items) {
            text.append("  - ").append(item).append('\n');
        }
    }

    private static String formatPrice(BigDecimal price) {
        return String.format("LKR %,.2f", price);
    }
}
