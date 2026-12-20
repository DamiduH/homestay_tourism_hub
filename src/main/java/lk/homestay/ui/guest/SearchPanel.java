package lk.homestay.ui.guest;

import lk.homestay.model.Property;
import lk.homestay.service.PropertyService;
import lk.homestay.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.util.List;

public class SearchPanel extends JPanel {
    private final PropertyService propertyService;
    private final JTextField locationField;
    private final JButton searchButton;
    private final JLabel emptyResultLabel;
    private final DefaultTableModel resultsTableModel;
    private final JTable resultsTable;
    private final JButton viewDetailsButton;

    public SearchPanel() {
        this.propertyService = new PropertyService();

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel topContainerPanel = new JPanel(new BorderLayout(0, 6));

        JPanel searchBarPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBarPanel.add(new JLabel("Location"));
        locationField = new JTextField(26);
        locationField.addActionListener(e -> performSearch());
        searchBarPanel.add(locationField);

        searchButton = new JButton("Search");
        searchButton.addActionListener(e -> performSearch());
        searchBarPanel.add(searchButton);
        topContainerPanel.add(searchBarPanel, BorderLayout.NORTH);

        emptyResultLabel = new JLabel(" ");
        emptyResultLabel.setVisible(false);
        topContainerPanel.add(emptyResultLabel, BorderLayout.SOUTH);

        add(topContainerPanel, BorderLayout.NORTH);

        resultsTableModel = new DefaultTableModel(
                new Object[]{"ID", "Property", "Location", "Price per night", "Max guests", "Host"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        resultsTable = new JTable(resultsTableModel);
        resultsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        resultsTable.setRowHeight(24);
        resultsTable.getTableHeader().setReorderingAllowed(false);
        resultsTable.removeColumn(resultsTable.getColumnModel().getColumn(0));
        resultsTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && resultsTable.getSelectedRow() != -1) {
                    openSelectedPropertyDetails();
                }
            }
        });

        add(new JScrollPane(resultsTable), BorderLayout.CENTER);

        JPanel bottomBarPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        viewDetailsButton = new JButton("View details");
        viewDetailsButton.addActionListener(e -> openSelectedPropertyDetails());
        bottomBarPanel.add(viewDetailsButton);

        add(bottomBarPanel, BorderLayout.SOUTH);
    }

    public void refresh() {
        String currentText = locationField.getText();
        if (currentText != null && !currentText.trim().isEmpty()) {
            performSearch();
        }
    }

    private void performSearch() {
        try {
            String queryText = locationField.getText();
            List<Property> properties = propertyService.searchByLocation(queryText);
            resultsTableModel.setRowCount(0);

            if (properties.isEmpty()) {
                emptyResultLabel.setText("No homestays found for \"" + queryText.trim() + "\".");
                emptyResultLabel.setVisible(true);
            } else {
                emptyResultLabel.setText(" ");
                emptyResultLabel.setVisible(false);
                for (Property property : properties) {
                    resultsTableModel.addRow(new Object[]{
                            property.getPropertyId(),
                            safeText(property.getPropertyName()),
                            safeText(property.getLocation()),
                            formatMoney(property.getPricePerNight()),
                            property.getMaximumGuests(),
                            safeText(property.getHostName())
                    });
                }
            }
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void openSelectedPropertyDetails() {
        int viewRow = resultsTable.getSelectedRow();
        if (viewRow == -1) {
            UiUtil.showError(this, "Please select a property first.");
            return;
        }
        int modelRow = resultsTable.convertRowIndexToModel(viewRow);
        int propertyId = ((Number) resultsTableModel.getValueAt(modelRow, 0)).intValue();
        Window owner = SwingUtilities.getWindowAncestor(this);
        new PropertyDetailsDialog(owner, propertyId).setVisible(true);
    }

    private static String formatMoney(BigDecimal amount) {
        return amount == null ? "LKR 0.00" : String.format("LKR %,.2f", amount);
    }

    private static String safeText(String value) {
        return value == null ? "" : value;
    }
}
