package lk.homestay.ui.auth;

import lk.homestay.model.Guest;
import lk.homestay.service.AuthService;
import lk.homestay.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Modal registration dialog for new guest accounts.
 */
public class GuestRegisterDialog extends JDialog {

    private final AuthService authService;
    private final JTextField nameField;
    private final JTextField emailField;
    private final JTextField phoneField;
    private final JTextField nationalityField;
    private final JPasswordField passwordField;
    private final JPasswordField confirmPasswordField;
    private String registeredEmail;

    public GuestRegisterDialog(JFrame owner) {
        super(owner, "Register as Guest", true);
        this.authService = new AuthService();

        JPanel root = new JPanel(new BorderLayout(10, 12));
        root.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 4, 5, 4);
        gbc.anchor = GridBagConstraints.WEST;

        nameField = new JTextField(22);
        emailField = new JTextField(22);
        phoneField = new JTextField(22);
        nationalityField = new JTextField(22);
        passwordField = new JPasswordField(22);
        confirmPasswordField = new JPasswordField(22);

        addRow(formPanel, gbc, 0, "Full name:", nameField);
        addRow(formPanel, gbc, 1, "Email:", emailField);
        addRow(formPanel, gbc, 2, "Phone:", phoneField);
        addRow(formPanel, gbc, 3, "Nationality:", nationalityField);
        addRow(formPanel, gbc, 4, "Password:", passwordField);
        addRow(formPanel, gbc, 5, "Confirm password:", confirmPasswordField);

        root.add(formPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton cancelButton = new JButton("Cancel");
        JButton registerButton = new JButton("Register");
        buttonPanel.add(cancelButton);
        buttonPanel.add(registerButton);
        root.add(buttonPanel, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(registerButton);

        registerButton.addActionListener(e -> onRegister());
        cancelButton.addActionListener(e -> dispose());

        setContentPane(root);
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, JTextField field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.fill = GridBagConstraints.NONE;
        gbc.weightx = 0;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        panel.add(field, gbc);
    }

    private void onRegister() {
        try {
            Guest guest = authService.registerGuest(
                    nameField.getText(),
                    emailField.getText(),
                    new String(passwordField.getPassword()),
                    new String(confirmPasswordField.getPassword()),
                    phoneField.getText(),
                    nationalityField.getText()
            );
            this.registeredEmail = guest.getEmail();
            UiUtil.showInfo(this, "Registration successful. You can now log in.");
            dispose();
        } catch (Exception ex) {
            passwordField.setText("");
            confirmPasswordField.setText("");
            UiUtil.handle(this, ex);
        }
    }

    public String getRegisteredEmail() {
        return registeredEmail;
    }
}
