package com.hopebridge.view.core;

import com.hopebridge.model.core.CommunicationChannel;
import com.hopebridge.model.core.Role;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.util.Arrays;

/** Self-registration screen. Only self-registrable roles (no Admin) are offered. */
public class RegisterPanel extends JPanel {
    private final JTextField fullNameField = new JTextField(24);
    private final JTextField emailField = new JTextField(24);
    private final JPasswordField passwordField = new JPasswordField(24);
    private final JPasswordField confirmPasswordField = new JPasswordField(24);
    private final JTextField phoneField = new JTextField(24);
    private final JComboBox<Role> roleCombo = new JComboBox<>(
            Arrays.stream(Role.values()).filter(Role::isSelfRegistrable).toArray(Role[]::new));
    private final JComboBox<CommunicationChannel> channelCombo = new JComboBox<>(CommunicationChannel.values());
    private final JButton registerButton = new JButton("Register");
    private final JButton backButton = new JButton("Back to login");
    private final JLabel errorLabel = new JLabel(" ");

    public RegisterPanel() {
        super(new GridBagLayout());
        roleCombo.setRenderer(new LabelRenderer<Role>(Role::getLabel));
        channelCombo.setRenderer(new LabelRenderer<CommunicationChannel>(CommunicationChannel::getLabel));
        errorLabel.setForeground(new Color(0xB00020));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Create a HopeBridge account"),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;
        addRow(form, gbc, row++, "Full name:", fullNameField);
        addRow(form, gbc, row++, "Email:", emailField);
        addRow(form, gbc, row++, "Password (min 8):", passwordField);
        addRow(form, gbc, row++, "Confirm password:", confirmPasswordField);
        addRow(form, gbc, row++, "Phone (optional):", phoneField);
        addRow(form, gbc, row++, "I am a:", roleCombo);
        addRow(form, gbc, row++, "Preferred channel:", channelCombo);

        JPanel buttons = new JPanel();
        buttons.add(registerButton);
        buttons.add(backButton);
        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        form.add(buttons, gbc);
        gbc.gridy = row;
        form.add(errorLabel, gbc);

        add(form);
    }

    private void addRow(JPanel form, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridwidth = 1;
        gbc.gridx = 0;
        gbc.gridy = row;
        form.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        form.add(field, gbc);
    }

    public String getFullName() {
        return fullNameField.getText().trim();
    }

    public String getEmail() {
        return emailField.getText().trim();
    }

    public String getPassword() {
        return readAndClear(passwordField);
    }

    public String getConfirmPassword() {
        return readAndClear(confirmPasswordField);
    }

    public String getPhone() {
        return phoneField.getText().trim();
    }

    public Role getSelectedRole() {
        return (Role) roleCombo.getSelectedItem();
    }

    public CommunicationChannel getSelectedChannel() {
        return (CommunicationChannel) channelCombo.getSelectedItem();
    }

    public void addRegisterListener(ActionListener listener) {
        registerButton.addActionListener(listener);
    }

    public void addBackListener(ActionListener listener) {
        backButton.addActionListener(listener);
    }

    public void showError(String message) {
        errorLabel.setText(message == null || message.isBlank() ? " " : message);
    }

    public void clear() {
        fullNameField.setText("");
        emailField.setText("");
        passwordField.setText("");
        confirmPasswordField.setText("");
        phoneField.setText("");
        roleCombo.setSelectedIndex(0);
        channelCombo.setSelectedIndex(0);
        showError(null);
    }

    private static String readAndClear(JPasswordField field) {
        char[] chars = field.getPassword();
        String value = new String(chars);
        Arrays.fill(chars, '\0');
        field.setText("");
        return value;
    }
}
