package com.hopebridge.view.core;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.util.Arrays;

/** Login screen. View only: no services, no SQL, no business rules. */
public class LoginPanel extends JPanel {
    private final JTextField emailField = new JTextField(24);
    private final JPasswordField passwordField = new JPasswordField(24);
    private final JButton loginButton = new JButton("Log in");
    private final JButton registerButton = new JButton("Create account");
    private final JLabel errorLabel = new JLabel(" ");

    public LoginPanel() {
        super(new GridBagLayout());
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Welcome to HopeBridge"),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        errorLabel.setForeground(new Color(0xB00020));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;

        JLabel title = new JLabel("Sign in");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        form.add(title, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 1;
        form.add(new JLabel("Email:"), gbc);
        gbc.gridx = 1;
        form.add(emailField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        form.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        form.add(passwordField, gbc);

        JPanel buttons = new JPanel();
        buttons.add(loginButton);
        buttons.add(registerButton);
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        form.add(buttons, gbc);

        gbc.gridy = 4;
        form.add(errorLabel, gbc);

        add(form);
    }

    public String getEmail() {
        return emailField.getText().trim();
    }

    public void setEmail(String email) {
        emailField.setText(email);
    }

    /** Returns the typed password and clears the field so it doesn't stay in memory. */
    public String getPassword() {
        char[] chars = passwordField.getPassword();
        String password = new String(chars);
        Arrays.fill(chars, '\0');
        passwordField.setText("");
        return password;
    }

    /** Login button and Enter in either field. */
    public void addLoginListener(ActionListener listener) {
        loginButton.addActionListener(listener);
        passwordField.addActionListener(listener);
        emailField.addActionListener(listener);
    }

    public void addGoToRegisterListener(ActionListener listener) {
        registerButton.addActionListener(listener);
    }

    public void showError(String message) {
        errorLabel.setText(message == null || message.isBlank() ? " " : message);
    }

    public void clear() {
        emailField.setText("");
        passwordField.setText("");
        showError(null);
    }

    public void focusPassword() {
        passwordField.requestFocusInWindow();
    }
}
