package lk.homestay.ui;

import lk.homestay.model.User;
import lk.homestay.service.AuthService;
import lk.homestay.ui.auth.GuestRegisterDialog;
import lk.homestay.ui.auth.HostRegisterDialog;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Main login window and role router for the application.
 */
public class LoginFrame extends JFrame {

    private final AuthService authService;
    private final JTextField emailField;
    private final JPasswordField passwordField;

    public LoginFrame() {
        this.authService = new AuthService();

        setTitle("Local Homestay & Tourism Hub - Login");
        setSize(420, 300);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(10, 12));
        root.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JLabel headingLabel = new JLabel("Welcome");
        headingLabel.setFont(headingLabel.getFont().deriveFont(Font.BOLD, 18f));
        root.add(headingLabel, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = 0;
        formPanel.add(new JLabel("Email:"), gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        emailField = new JTextField(20);
        formPanel.add(emailField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.fill = GridBagConstraints.NONE;
        gbc.weightx = 0;
        formPanel.add(new JLabel("Password:"), gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        passwordField = new JPasswordField(20);
        formPanel.add(passwordField, gbc);

        root.add(formPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton registerGuestButton = new JButton("Register as guest");
        JButton registerHostButton = new JButton("Register as host");
        JButton loginButton = new JButton("Login");

        buttonPanel.add(registerGuestButton);
        buttonPanel.add(registerHostButton);
        buttonPanel.add(loginButton);
        root.add(buttonPanel, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(loginButton);

        loginButton.addActionListener(e -> onLogin());
        registerGuestButton.addActionListener(e -> onRegisterGuest());
        registerHostButton.addActionListener(e -> onRegisterHost());

        setContentPane(root);
    }

    private void onLogin() {
        try {
            String email = emailField.getText();
            String password = new String(passwordField.getPassword());
            User user = authService.login(email, password);
            routeByRole(user);
        } catch (Exception ex) {
            passwordField.setText("");
            UiUtil.handle(this, ex);
        }
    }

    private void routeByRole(User user) {
        // Phase 1/2 placeholder (Member 2 spec section 12).
        // Before Phase 3 integration, replace this with:
        // switch (user.getRole()) {
        //     case GUEST: new GuestHomeFrame().setVisible(true); break;
        //     case HOST:  new HostHomeFrame().setVisible(true);  break;
        //     case ADMIN: new AdminHomeFrame().setVisible(true); break;
        // }
        // dispose();
        UiUtil.showInfo(this, "Logged in as " + user.getRole().toDb());
        dispose();
    }

    private void onRegisterGuest() {
        GuestRegisterDialog dialog = new GuestRegisterDialog(this);
        dialog.setVisible(true);
        if (dialog.getRegisteredEmail() != null) {
            emailField.setText(dialog.getRegisteredEmail());
            passwordField.setText("");
            passwordField.requestFocusInWindow();
        }
    }

    private void onRegisterHost() {
        HostRegisterDialog dialog = new HostRegisterDialog(this);
        dialog.setVisible(true);
        if (dialog.getRegisteredEmail() != null) {
            emailField.setText(dialog.getRegisteredEmail());
            passwordField.setText("");
            passwordField.requestFocusInWindow();
        }
    }
}
