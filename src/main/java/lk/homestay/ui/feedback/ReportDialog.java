package lk.homestay.ui.feedback;

import lk.homestay.model.enums.ReportItemType;
import lk.homestay.service.ReportService;
import lk.homestay.ui.UiUtil;
import lk.homestay.util.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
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

public class ReportDialog extends JDialog {

    private final ReportService reportService;
    private final ReportItemType itemType;
    private final int itemId;

    private JTextArea reasonArea;
    private JLabel counterLabel;
    private boolean submitted = false;

    public ReportDialog(Window owner, ReportItemType type, int itemId) {
        this(owner, new ReportService(null, null), type, itemId);
    }

    public ReportDialog(Window owner, ReportService reportService, ReportItemType type, int itemId) {
        super(owner, "Report", ModalityType.APPLICATION_MODAL);
        this.reportService = reportService;
        this.itemType = type;
        this.itemId = itemId;
        initComponents();
        pack();
        setMinimumSize(new Dimension(440, 300));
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

        String targetText = formatTargetLabel(itemType, itemId);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        formPanel.add(new JLabel("Reporting: " + targetText), gbc);

        gbc.gridy = 1;
        gbc.gridwidth = 1;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        formPanel.add(new JLabel("Reason:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        reasonArea = new JTextArea(5, 28);
        reasonArea.setLineWrap(true);
        reasonArea.setWrapStyleWord(true);
        formPanel.add(new JScrollPane(reasonArea), gbc);

        counterLabel = new JLabel("0/" + ReportService.MAX_REASON);
        reasonArea.getDocument().addDocumentListener(new DocumentListener() {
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

        add(formPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        JButton sendBtn = new JButton("Send report");
        JButton cancelBtn = new JButton("Cancel");

        sendBtn.addActionListener(e -> onSend());
        cancelBtn.addActionListener(e -> dispose());

        buttonPanel.add(sendBtn);
        buttonPanel.add(cancelBtn);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    private void updateCounter() {
        int len = reasonArea.getText() != null ? reasonArea.getText().length() : 0;
        counterLabel.setText(len + "/" + ReportService.MAX_REASON);
    }

    private String formatTargetLabel(ReportItemType type, int id) {
        if (type == null) {
            return "#" + id;
        }
        String label;
        switch (type) {
            case PROPERTY:
                label = "Property";
                break;
            case USER:
                label = "User";
                break;
            case REVIEW:
                label = "Review";
                break;
            default:
                label = type.name();
                break;
        }
        return label + " #" + id;
    }

    private void onSend() {
        try {
            reportService.submitReport(itemType, itemId, reasonArea.getText());
            submitted = true;
            UiUtil.showInfo(this, "Report sent. An administrator will review it.");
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
}
