package com.hopebridge.view.core;

import com.hopebridge.model.core.CommunicationChannel;
import com.hopebridge.model.core.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.util.Arrays;

/** The logged-in user's own profile: contact details, preferred channel and password. */
public class ProfilePanel extends JPanel {
    private final JLabel emailValue = new JLabel();
    private final JLabel roleValue = new JLabel();
    private final JTextField fullNameField = new JTextField(24);
    private final JTextField phoneField = new JTextField(24);
    private final JComboBox<CommunicationChannel> channelCombo = new JComboBox<>(CommunicationChannel.values());
    private final JButton saveButton = new JButton("Save profile");

    private final JPasswordField currentPasswordField = new JPasswordField(24);
    private final JPasswordField newPasswordField = new JPasswordField(24);
    private final JPasswordField confirmPasswordField = new JPasswordField(24);
    private final JButton changePasswordButton = new JButton("Change password");

    public ProfilePanel() {
        super(new FlowLayout(FlowLayout.LEFT, 16, 16));
        channelCombo.setRenderer(new LabelRenderer<CommunicationChannel>(CommunicationChannel::getLabel));

        JPanel details = new JPanel(new GridBagLayout());
        details.setBorder(BorderFactory.createTitledBorder("My profile"));
        GridBagConstraints gbc = newConstraints();
        int row = 0;
        addRow(details, gbc, row++, "Email:", emailValue);
        addRow(details, gbc, row++, "Role:", roleValue);
        addRow(details, gbc, row++, "Full name:", fullNameField);
        addRow(details, gbc, row++, "Phone:", phoneField);
        addRow(details, gbc, row++, "Preferred channel:", channelCombo);
        gbc.gridx = 1;
        gbc.gridy = row;
        details.add(saveButton, gbc);

        JPanel password = new JPanel(new GridBagLayout());
        password.setBorder(BorderFactory.createTitledBorder("Change password"));
        gbc = newConstraints();
        row = 0;
        addRow(password, gbc, row++, "Current password:", currentPasswordField);
        addRow(password, gbc, row++, "New password:", newPasswordField);
        addRow(password, gbc, row++, "Confirm new password:", confirmPasswordField);
        gbc.gridx = 1;
        gbc.gridy = row;
        password.add(changePasswordButton, gbc);

        add(details);
        add(password);
    }

    private static GridBagConstraints newConstraints() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 8, 5, 8);
        gbc.anchor = GridBagConstraints.WEST;
        return gbc;
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        panel.add(field, gbc);
    }

    public void setUser(User user) {
        emailValue.setText(user.getEmail());
        roleValue.setText(user.getRole().getLabel());
        fullNameField.setText(user.getFullName());
        phoneField.setText(user.getPhone() == null ? "" : user.getPhone());
        channelCombo.setSelectedItem(user.getPreferredChannel());
    }

    public String getFullName() {
        return fullNameField.getText().trim();
    }

    public String getPhone() {
        return phoneField.getText().trim();
    }

    public CommunicationChannel getSelectedChannel() {
        return (CommunicationChannel) channelCombo.getSelectedItem();
    }

    public String getCurrentPassword() {
        return readAndClear(currentPasswordField);
    }

    public String getNewPassword() {
        return readAndClear(newPasswordField);
    }

    public String getConfirmPassword() {
        return readAndClear(confirmPasswordField);
    }

    public void addSaveListener(ActionListener listener) {
        saveButton.addActionListener(listener);
    }

    public void addChangePasswordListener(ActionListener listener) {
        changePasswordButton.addActionListener(listener);
    }

    private static String readAndClear(JPasswordField field) {
        char[] chars = field.getPassword();
        String value = new String(chars);
        Arrays.fill(chars, '\0');
        field.setText("");
        return value;
    }
}
