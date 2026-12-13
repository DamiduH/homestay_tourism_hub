package lk.homestay.ui.auth;

import lk.homestay.model.Guest;
import lk.homestay.model.Host;
import lk.homestay.model.User;
import lk.homestay.service.AuthService;
import lk.homestay.ui.UiUtil;
import lk.homestay.util.Session;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.format.DateTimeFormatter;

/**
 * Profile tab panel for viewing and updating guest or host account details.
 */
public class ProfilePanel extends JPanel {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final AuthService authService;
    private final JLabel roleValueLabel;
    private final JLabel memberSinceLabel;
    private final JLabel extraFieldLabel;
    private final JTextField nameField;
    private final JTextField emailField;
    private final JTextField phoneField;
    private final JTextField extraField;

    public ProfilePanel() {
        this.authService = new AuthService();

        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JPanel formWrapper = new JPanel(new BorderLayout(0, 12));

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 8);
        gbc.anchor = GridBagConstraints.WEST;

        roleValueLabel = new JLabel("Role: -");
        memberSinceLabel = new JLabel("Member since: -");

        gbc.gridx = 0;
        gbc.gridy = 0;
        formPanel.add(roleValueLabel, gbc);

        gbc.gridx = 1;
        formPanel.add(memberSinceLabel, gbc);

        nameField = new JTextField(24);
        emailField = new JTextField(24);
        phoneField = new JTextField(24);
        extraField = new JTextField(24);
        extraFieldLabel = new JLabel("Nationality:");

        addRow(formPanel, gbc, 1, new JLabel("Full name:"), nameField);
        addRow(formPanel, gbc, 2, new JLabel("Email:"), emailField);
        addRow(formPanel, gbc, 3, new JLabel("Phone:"), phoneField);
        addRow(formPanel, gbc, 4, extraFieldLabel, extraField);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton saveButton = new JButton("Save changes");
        JButton resetButton = new JButton("Reset");
        buttonPanel.add(saveButton);
        buttonPanel.add(resetButton);

        saveButton.addActionListener(e -> onSave());
        resetButton.addActionListener(e -> refresh());

        formWrapper.add(formPanel, BorderLayout.NORTH);
        formWrapper.add(buttonPanel, BorderLayout.CENTER);

        add(formWrapper, BorderLayout.NORTH);

        refresh();
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, JLabel label, JTextField field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.fill = GridBagConstraints.NONE;
        gbc.weightx = 0;
        panel.add(label, gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        panel.add(field, gbc);
    }

    public void refresh() {
        User user = Session.getCurrentUser();
        if (user == null) {
            roleValueLabel.setText("Role: -");
            memberSinceLabel.setText("Member since: -");
            nameField.setText("");
            emailField.setText("");
            phoneField.setText("");
            extraField.setText("");
            return;
        }

        if (user instanceof Guest) {
            roleValueLabel.setText("Role: Guest");
            extraFieldLabel.setText("Nationality:");
            extraField.setText(((Guest) user).getNationality() != null ? ((Guest) user).getNationality() : "");
        } else if (user instanceof Host) {
            roleValueLabel.setText("Role: Host");
            extraFieldLabel.setText("NIC number:");
            extraField.setText(((Host) user).getNicNumber() != null ? ((Host) user).getNicNumber() : "");
        } else {
            roleValueLabel.setText("Role: Admin");
            extraFieldLabel.setText("Details:");
            extraField.setText("");
        }

        String memberSince = user.getCreatedAt() != null
                ? user.getCreatedAt().format(DATE_FORMATTER)
                : "-";
        memberSinceLabel.setText("Member since: " + memberSince);

        nameField.setText(user.getName() != null ? user.getName() : "");
        emailField.setText(user.getEmail() != null ? user.getEmail() : "");
        phoneField.setText(user.getPhoneNumber() != null ? user.getPhoneNumber() : "");
    }

    private void onSave() {
        try {
            authService.updateProfile(
                    nameField.getText(),
                    emailField.getText(),
                    phoneField.getText(),
                    extraField.getText()
            );
            UiUtil.showInfo(this, "Profile updated.");
            refresh();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }
}
