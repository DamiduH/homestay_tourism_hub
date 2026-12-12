package lk.homestay.ui.host;

import lk.homestay.model.Property;
import lk.homestay.model.enums.PropertyStatus;
import lk.homestay.service.PropertyService;
import lk.homestay.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Window;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MyPropertiesPanel extends JPanel {
    private static final int COL_ID = 0;
    private static final int COL_NAME = 1;
    private static final int COL_LOCATION = 2;
    private static final int COL_PRICE = 3;
    private static final int COL_MAX_GUESTS = 4;
    private static final int COL_STATUS = 5;

    private final PropertyService propertyService;
    private final DefaultTableModel tableModel;
    private final JTable propertiesTable;
    private final JLabel emptyStateLabel;

    private final JButton addButton;
    private final JButton editButton;
    private final JButton changePriceButton;
    private final JButton availabilityButton;
    private final JButton deactivateButton;
    private final JButton refreshButton;

    private List<Property> currentProperties = new ArrayList<>();

    public MyPropertiesPanel() {
        this(new PropertyService());
    }

    public MyPropertiesPanel(PropertyService propertyService) {
        this.propertyService = propertyService != null ? propertyService : new PropertyService();

        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        addButton = new JButton("Add property");
        editButton = new JButton("Edit");
        changePriceButton = new JButton("Change price");
        availabilityButton = new JButton("Availability");
        deactivateButton = new JButton("Deactivate");
        refreshButton = new JButton("Refresh");

        buttonBar.add(addButton);
        buttonBar.add(editButton);
        buttonBar.add(changePriceButton);
        buttonBar.add(availabilityButton);
        buttonBar.add(deactivateButton);
        buttonBar.add(refreshButton);

        topPanel.add(buttonBar);

        emptyStateLabel = new JLabel("You have no properties yet.");
        emptyStateLabel.setBorder(BorderFactory.createEmptyBorder(8, 4, 2, 4));
        emptyStateLabel.setVisible(false);
        topPanel.add(emptyStateLabel);

        add(topPanel, BorderLayout.NORTH);

        String[] columns = {
                "ID",
                "Name",
                "Location",
                "Price per night",
                "Max guests",
                "Status"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        propertiesTable = new JTable(tableModel);
        propertiesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        propertiesTable.setRowHeight(24);
        hideIdColumn();

        add(new JScrollPane(propertiesTable), BorderLayout.CENTER);

        propertiesTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateActionStates();
            }
        });

        addButton.addActionListener(e -> handleAddProperty());
        editButton.addActionListener(e -> handleEditProperty());
        changePriceButton.addActionListener(e -> handleChangePrice());
        availabilityButton.addActionListener(e -> handleAvailability());
        deactivateButton.addActionListener(e -> handleDeactivate());
        refreshButton.addActionListener(e -> refresh());

        updateActionStates();
    }

    private void hideIdColumn() {
        TableColumnModel columnModel = propertiesTable.getColumnModel();
        if (columnModel.getColumnCount() > COL_ID) {
            columnModel.getColumn(COL_ID).setMinWidth(0);
            columnModel.getColumn(COL_ID).setMaxWidth(0);
            columnModel.getColumn(COL_ID).setPreferredWidth(0);
        }
    }

    public void refresh() {
        try {
            List<Property> list = propertyService.getMyProperties();
            currentProperties = list != null ? list : new ArrayList<>();
            tableModel.setRowCount(0);

            for (Property p : currentProperties) {
                if (p == null) {
                    continue;
                }
                tableModel.addRow(new Object[]{
                        p.getPropertyId(),
                        p.getPropertyName(),
                        p.getLocation(),
                        formatLkr(p.getPricePerNight()),
                        p.getMaximumGuests(),
                        formatStatus(p.getActiveStatus())
                });
            }

            emptyStateLabel.setVisible(currentProperties.isEmpty());
            updateActionStates();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private Property getSelectedProperty() {
        int selectedRow = propertiesTable.getSelectedRow();
        if (selectedRow < 0) {
            UiUtil.showInfo(this, "Please select a property first.");
            return null;
        }
        int modelRow = propertiesTable.convertRowIndexToModel(selectedRow);
        Object idObj = tableModel.getValueAt(modelRow, COL_ID);
        if (!(idObj instanceof Integer propertyId)) {
            UiUtil.showInfo(this, "Please select a property first.");
            return null;
        }
        for (Property p : currentProperties) {
            if (p != null && p.getPropertyId() == propertyId) {
                return p;
            }
        }
        UiUtil.showInfo(this, "Please select a property first.");
        return null;
    }

    private void updateActionStates() {
        int selectedRow = propertiesTable.getSelectedRow();
        if (selectedRow < 0) {
            deactivateButton.setEnabled(false);
            return;
        }
        int modelRow = propertiesTable.convertRowIndexToModel(selectedRow);
        Object statusVal = tableModel.getValueAt(modelRow, COL_STATUS);
        deactivateButton.setEnabled("Active".equals(statusVal));
    }

    private void handleAddProperty() {
        try {
            Window owner = SwingUtilities.getWindowAncestor(this);
            openDialogSafely("lk.homestay.ui.host.PropertyFormDialog",
                    new Class<?>[]{Window.class},
                    new Object[]{owner});
            refresh();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void handleEditProperty() {
        Property selected = getSelectedProperty();
        if (selected == null) {
            return;
        }
        try {
            Window owner = SwingUtilities.getWindowAncestor(this);
            openDialogSafely("lk.homestay.ui.host.PropertyFormDialog",
                    new Class<?>[]{Window.class, int.class},
                    new Object[]{owner, selected.getPropertyId()});
            refresh();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void handleChangePrice() {
        Property selected = getSelectedProperty();
        if (selected == null) {
            return;
        }
        try {
            BigDecimal currentPrice = selected.getPricePerNight();
            String initialValue = currentPrice != null ? currentPrice.toPlainString() : "";
            String input = JOptionPane.showInputDialog(this, "New price per night (LKR):", initialValue);
            if (input == null) {
                return;
            }
            String trimmed = input.trim();
            if (trimmed.isEmpty()) {
                UiUtil.showError(this, "Please enter a valid price.");
                return;
            }
            BigDecimal newPrice;
            try {
                newPrice = new BigDecimal(trimmed);
            } catch (NumberFormatException nfe) {
                UiUtil.showError(this, "Please enter a valid price.");
                return;
            }

            propertyService.setPrice(selected.getPropertyId(), newPrice);
            UiUtil.showInfo(this, "Price updated.");
            refresh();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void handleAvailability() {
        Property selected = getSelectedProperty();
        if (selected == null) {
            return;
        }
        try {
            Window owner = SwingUtilities.getWindowAncestor(this);
            openDialogSafely("lk.homestay.ui.host.AvailabilityDialog",
                    new Class<?>[]{Window.class, int.class},
                    new Object[]{owner, selected.getPropertyId()});
            refresh();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void handleDeactivate() {
        Property selected = getSelectedProperty();
        if (selected == null) {
            return;
        }
        try {
            String name = selected.getPropertyName() != null ? selected.getPropertyName() : "";
            boolean confirmed = UiUtil.confirm(this, "Deactivate " + name + "? Guests will no longer see it.");
            if (!confirmed) {
                return;
            }
            propertyService.deactivateProperty(selected.getPropertyId());
            UiUtil.showInfo(this, "Property deactivated.");
            refresh();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void openDialogSafely(String className, Class<?>[] paramTypes, Object[] args) throws Exception {
        try {
            Class<?> dialogClass = Class.forName(className);
            Constructor<?> ctor = dialogClass.getConstructor(paramTypes);
            Object dialogObj = ctor.newInstance(args);
            try {
                Method setVisibleMethod = dialogClass.getMethod("setVisible", boolean.class);
                setVisibleMethod.invoke(dialogObj, true);
            } catch (NoSuchMethodException ignored) {
                if (dialogObj instanceof Component comp) {
                    comp.setVisible(true);
                }
            }
        } catch (ClassNotFoundException | NoSuchMethodException ex) {
            UiUtil.showInfo(this, className + " is not yet implemented.");
        } catch (java.lang.reflect.InvocationTargetException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof Exception exc) {
                throw exc;
            }
            throw new Exception(cause);
        }
    }

    private String formatLkr(BigDecimal price) {
        BigDecimal safePrice = price != null ? price : BigDecimal.ZERO;
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        DecimalFormat formatter = new DecimalFormat("#,##0.00", symbols);
        return "LKR " + formatter.format(safePrice);
    }

    private String formatStatus(PropertyStatus status) {
        if (status == PropertyStatus.INACTIVE) {
            return "Inactive";
        }
        return "Active";
    }
}