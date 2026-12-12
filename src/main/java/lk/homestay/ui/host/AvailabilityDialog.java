package lk.homestay.ui.host;

import lk.homestay.model.Property;
import lk.homestay.model.UnavailablePeriod;
import lk.homestay.service.PropertyService;
import lk.homestay.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AvailabilityDialog extends JDialog {
    private static final int COL_ID = 0;
    private static final int COL_START = 1;
    private static final int COL_END = 2;
    private static final int COL_REASON = 3;

    private final PropertyService propertyService;
    private final int propertyId;

    private final JLabel propertyNameLabel;
    private final DefaultTableModel tableModel;
    private final JTable periodsTable;

    private final JTextField startDateField;
    private final JTextField endDateField;
    private final JTextField reasonField;

    private List<UnavailablePeriod> currentPeriods = new ArrayList<>();

    public AvailabilityDialog(Window owner, int propertyId) {
        this(owner, null, propertyId);
    }

    public AvailabilityDialog(Window owner, PropertyService propertyService, int propertyId) {
        super(owner, "Availability", ModalityType.APPLICATION_MODAL);
        this.propertyService = propertyService != null ? propertyService : new PropertyService();
        this.propertyId = propertyId;

        setSize(620, 440);
        setLocationRelativeTo(owner);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 4, 12));
        propertyNameLabel = new JLabel("Property #" + propertyId);
        propertyNameLabel.setFont(propertyNameLabel.getFont().deriveFont(Font.BOLD, 14f));
        topPanel.add(propertyNameLabel, BorderLayout.WEST);
        add(topPanel, BorderLayout.NORTH);

        String[] columns = {"ID", "Start", "End", "Reason"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        periodsTable = new JTable(tableModel);
        periodsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        periodsTable.setRowHeight(24);
        hideIdColumn();

        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(4, 12, 8, 12));

        JScrollPane tableScroll = new JScrollPane(periodsTable);
        centerPanel.add(tableScroll);

        startDateField = new JTextField(12);
        endDateField = new JTextField(12);
        reasonField = new JTextField(24);

        centerPanel.add(buildInputsPanel());
        add(centerPanel, BorderLayout.CENTER);
        add(buildButtonBar(), BorderLayout.SOUTH);

        loadPropertyName();
        refreshBlockedPeriods();
    }

    private void hideIdColumn() {
        TableColumnModel columnModel = periodsTable.getColumnModel();
        if (columnModel.getColumnCount() > COL_ID) {
            columnModel.getColumn(COL_ID).setMinWidth(0);
            columnModel.getColumn(COL_ID).setMaxWidth(0);
            columnModel.getColumn(COL_ID).setPreferredWidth(0);
        }
    }

    private JPanel buildInputsPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Block Dates (yyyy-MM-dd)"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        panel.add(new JLabel("Start date:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.4;
        panel.add(startDateField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        panel.add(new JLabel("End date:"), gbc);

        gbc.gridx = 3;
        gbc.weightx = 0.4;
        panel.add(endDateField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        panel.add(new JLabel("Reason:"), gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        panel.add(reasonField, gbc);

        return panel;
    }

    private JPanel buildButtonBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton blockButton = new JButton("Block dates");
        JButton removeButton = new JButton("Remove selected");
        JButton closeButton = new JButton("Close");

        blockButton.addActionListener(e -> handleBlockDates());
        removeButton.addActionListener(e -> handleRemoveSelected());
        closeButton.addActionListener(e -> dispose());

        bar.add(blockButton);
        bar.add(removeButton);
        bar.add(closeButton);
        return bar;
    }

    private void loadPropertyName() {
        try {
            Property prop = propertyService.getPropertyDetails(propertyId);
            if (prop != null && prop.getPropertyName() != null && !prop.getPropertyName().isBlank()) {
                propertyNameLabel.setText(prop.getPropertyName());
                return;
            }
        } catch (Exception ignored) {
            // Fall back to getMyProperties() if the property is inactive or host status check blocks details.
        }

        try {
            List<Property> mine = propertyService.getMyProperties();
            if (mine != null) {
                for (Property p : mine) {
                    if (p != null && p.getPropertyId() == propertyId
                            && p.getPropertyName() != null && !p.getPropertyName().isBlank()) {
                        propertyNameLabel.setText(p.getPropertyName());
                        return;
                    }
                }
            }
        } catch (Exception ignored) {
            // Keep default label if unavailable.
        }
    }

    private void refreshBlockedPeriods() {
        try {
            List<UnavailablePeriod> periods = propertyService.getBlockedPeriods(propertyId);
            currentPeriods = periods != null ? periods : new ArrayList<>();
            tableModel.setRowCount(0);

            for (UnavailablePeriod period : currentPeriods) {
                if (period == null) {
                    continue;
                }
                tableModel.addRow(new Object[]{
                        period.getUnavailableId(),
                        period.getStartDate() != null ? period.getStartDate().toString() : "",
                        period.getEndDate() != null ? period.getEndDate().toString() : "",
                        period.getReason() != null ? period.getReason() : ""
                });
            }
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private LocalDate parseOptionalDate(String rawText) throws Exception {
        if (rawText == null || rawText.trim().isEmpty()) {
            return null;
        }
        return UiUtil.parseDate(rawText.trim());
    }

    private void handleBlockDates() {
        try {
            LocalDate start = parseOptionalDate(startDateField.getText());
            LocalDate end = parseOptionalDate(endDateField.getText());
            String reasonText = reasonField.getText() != null ? reasonField.getText().trim() : null;
            if (reasonText != null && reasonText.isEmpty()) {
                reasonText = null;
            }

            propertyService.blockDates(propertyId, start, end, reasonText);
            UiUtil.showInfo(this, "Dates blocked.");
            startDateField.setText("");
            endDateField.setText("");
            reasonField.setText("");
            refreshBlockedPeriods();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void handleRemoveSelected() {
        int selectedRow = periodsTable.getSelectedRow();
        if (selectedRow < 0) {
            UiUtil.showInfo(this, "Please select a blocked period first.");
            return;
        }
        int modelRow = periodsTable.convertRowIndexToModel(selectedRow);
        Object idObj = tableModel.getValueAt(modelRow, COL_ID);
        if (!(idObj instanceof Integer unavailableId)) {
            UiUtil.showInfo(this, "Please select a blocked period first.");
            return;
        }

        try {
            String startText = String.valueOf(tableModel.getValueAt(modelRow, COL_START));
            String endText = String.valueOf(tableModel.getValueAt(modelRow, COL_END));
            boolean confirmed = UiUtil.confirm(this,
                    "Remove blocked period from " + startText + " to " + endText + "?");
            if (!confirmed) {
                return;
            }

            propertyService.unblockDates(unavailableId);
            UiUtil.showInfo(this, "Dates released.");
            refreshBlockedPeriods();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }
}