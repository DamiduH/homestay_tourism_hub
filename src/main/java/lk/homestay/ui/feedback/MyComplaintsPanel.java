package lk.homestay.ui.feedback;

import lk.homestay.model.Complaint;
import lk.homestay.service.ComplaintService;
import lk.homestay.ui.UiUtil;
import lk.homestay.util.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class MyComplaintsPanel extends JPanel {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final String CHOOSE_CATEGORY = "Choose a category";

    private final ComplaintService complaintService;
    private JComboBox<String> categoryCombo;
    private JTextArea descriptionArea;
    private JLabel counterLabel;
    private DefaultTableModel tableModel;
    private JTable table;

    public MyComplaintsPanel(ComplaintService complaintService) {
        this.complaintService = complaintService;
        initComponents();
        refresh();
    }

    private void initComponents() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = 0;
        formPanel.add(new JLabel("Category:"), gbc);

        List<String> comboItems = new ArrayList<>();
        comboItems.add(CHOOSE_CATEGORY);
        for (String c : Complaint.CATEGORIES) {
            comboItems.add(c);
        }
        categoryCombo = new JComboBox<>(comboItems.toArray(new String[0]));

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        formPanel.add(categoryCombo, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        formPanel.add(new JLabel("Description:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        descriptionArea = new JTextArea(4, 30);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        formPanel.add(new JScrollPane(descriptionArea), gbc);

        counterLabel = new JLabel("0/" + ComplaintService.MAX_DESCRIPTION);
        descriptionArea.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { updateCounter(); }
            @Override
            public void removeUpdate(DocumentEvent e) { updateCounter(); }
            @Override
            public void changedUpdate(DocumentEvent e) { updateCounter(); }
        });

        gbc.gridy = 2;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.EAST;
        formPanel.add(counterLabel, gbc);

        JButton submitBtn = new JButton("Submit complaint");
        submitBtn.addActionListener(e -> onSubmit());
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnPanel.add(submitBtn);

        gbc.gridy = 3;
        gbc.anchor = GridBagConstraints.EAST;
        formPanel.add(btnPanel, gbc);

        String[] cols = {"Complaint ID", "Category", "Submitted", "Status", "Resolution"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, formPanel, new JScrollPane(table));
        split.setResizeWeight(0.45);
        add(split, BorderLayout.CENTER);
    }

    private void updateCounter() {
        int len = descriptionArea.getText() != null ? descriptionArea.getText().length() : 0;
        counterLabel.setText(len + "/" + ComplaintService.MAX_DESCRIPTION);
    }

    private void onSubmit() {
        String selectedCategory = (String) categoryCombo.getSelectedItem();
        if (CHOOSE_CATEGORY.equals(selectedCategory)) {
            selectedCategory = null;
        }

        try {
            complaintService.submitComplaint(selectedCategory, descriptionArea.getText());
            UiUtil.showInfo(this, "Complaint submitted.");
            categoryCombo.setSelectedIndex(0);
            descriptionArea.setText("");
            updateCounter();
            refresh();
        } catch (ValidationException ex) {
            UiUtil.handle(this, ex);
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    public void refresh() {
        tableModel.setRowCount(0);
        if (complaintService == null) {
            return;
        }
        try {
            List<Complaint> list = complaintService.getMyComplaints();
            if (list != null) {
                for (Complaint c : list) {
                    String dateStr = (c.getSubmissionDate() != null) ? c.getSubmissionDate().format(DATE_FMT) : "";
                    String statusStr = formatStatus(c);
                    String resolution = (c.getResolutionDetails() != null && !c.getResolutionDetails().trim().isEmpty())
                            ? c.getResolutionDetails().trim() : "";

                    tableModel.addRow(new Object[]{
                            c.getComplaintId(),
                            c.getCategory(),
                            dateStr,
                            statusStr,
                            resolution
                    });
                }
            }
        } catch (ValidationException ex) {
            UiUtil.handle(this, ex);
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private String formatStatus(Complaint c) {
        if (c.getComplaintStatus() == null) {
            return "";
        }
        switch (c.getComplaintStatus()) {
            case OPEN:
                return "Open";
            case RESOLVED:
                return "Resolved";
            default:
                return c.getComplaintStatus().name();
        }
    }
}
