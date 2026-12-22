package com.hopebridge.view.donation;

import com.hopebridge.model.core.LookupItem;
import com.hopebridge.model.donation.Donation;
import com.hopebridge.model.donation.DonationMethod;
import com.hopebridge.model.donation.PaymentProvider;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

public class DonationModulePanel extends JPanel {
    private final JTextField amountField = new JTextField(12);
    private final JComboBox<String> categoryCombo = new JComboBox<>();
    private final List<Integer> categoryIds = new ArrayList<>();
    private final JComboBox<DonationMethod> methodCombo = new JComboBox<>(DonationMethod.values());
    private final JComboBox<PaymentProvider> providerCombo = new JComboBox<>(PaymentProvider.values());
    private final JTextField itemDescriptionField = new JTextField(15);
    private final JTextField checkNumberField = new JTextField(10);
    private final JTextField dedicationField = new JTextField(15);
    private final JCheckBox coverFeesCheckBox = new JCheckBox("Cover processing fees");
    private final JCheckBox employerMatchCheckBox = new JCheckBox("Employer match");
    private final JButton donateButton = new JButton("Donate");
    private final JButton refreshButton = new JButton("Refresh");
    private final DefaultTableModel historyTableModel;
    private final JTable historyTable;
    private final JTextArea receiptArea = new JTextArea(18, 45);
    private final JLabel itemDescriptionLabel = new JLabel("Items description:");
    private final JLabel checkNumberLabel = new JLabel("Check number:");
    private final JLabel providerLabel = new JLabel("Payment provider:");

    public DonationModulePanel() {
        super(new BorderLayout());
        String[] columns = {"ID", "Date", "Method", "Final amount", "Status", "Reference"};
        historyTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        historyTable = new JTable(historyTableModel);
        receiptArea.setEditable(false);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("New Donation", buildFormTab());
        tabs.addTab("Donation History", buildHistoryTab());
        tabs.addTab("Receipt", buildReceiptTab());
        add(tabs, BorderLayout.CENTER);
        methodCombo.addActionListener(event -> updateMethodFieldsVisibility());
        updateMethodFieldsVisibility();
    }

    private JPanel buildFormTab() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;
        addRow(form, gbc, row++, new JLabel("Amount:"), amountField);
        addRow(form, gbc, row++, new JLabel("Category:"), categoryCombo);
        addRow(form, gbc, row++, new JLabel("Method:"), methodCombo);
        addRow(form, gbc, row++, providerLabel, providerCombo);
        addRow(form, gbc, row++, itemDescriptionLabel, itemDescriptionField);
        addRow(form, gbc, row++, checkNumberLabel, checkNumberField);
        addRow(form, gbc, row++, new JLabel("Dedication (optional):"), dedicationField);

        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.gridwidth = 2;
        form.add(coverFeesCheckBox, gbc);
        gbc.gridy = row++;
        form.add(employerMatchCheckBox, gbc);
        gbc.gridy = row;
        form.add(donateButton, gbc);
        return form;
    }

    private void addRow(JPanel form, GridBagConstraints gbc, int row, JLabel label, java.awt.Component field) {
        gbc.gridwidth = 1;
        gbc.gridx = 0;
        gbc.gridy = row;
        form.add(label, gbc);
        gbc.gridx = 1;
        form.add(field, gbc);
    }

    private JPanel buildHistoryTab() {
        JPanel historyPanel = new JPanel(new BorderLayout());
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topBar.add(refreshButton);
        historyPanel.add(topBar, BorderLayout.NORTH);
        historyPanel.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        return historyPanel;
    }

    private JPanel buildReceiptTab() {
        JPanel receiptPanel = new JPanel(new BorderLayout());
        receiptPanel.add(new JScrollPane(receiptArea), BorderLayout.CENTER);
        return receiptPanel;
    }

    public void updateMethodFieldsVisibility() {
        DonationMethod method = (DonationMethod) methodCombo.getSelectedItem();
        boolean online = method == DonationMethod.ONLINE;
        boolean inKind = method == DonationMethod.IN_KIND;
        boolean check = method == DonationMethod.CHECK;
        providerLabel.setVisible(online);
        providerCombo.setVisible(online);
        itemDescriptionLabel.setVisible(inKind);
        itemDescriptionField.setVisible(inKind);
        checkNumberLabel.setVisible(check);
        checkNumberField.setVisible(check);
    }

    public void setCategories(List<LookupItem> categories) {
        categoryCombo.removeAllItems();
        categoryIds.clear();
        for (LookupItem item : categories) {
            categoryCombo.addItem(item.getName());
            categoryIds.add(item.getId());
        }
    }

    public int getSelectedCategoryId() {
        int index = categoryCombo.getSelectedIndex();
        if (index < 0 || index >= categoryIds.size()) {
            throw new IllegalArgumentException("Category is required");
        }
        return categoryIds.get(index);
    }

    public String getAmountText() {
        return amountField.getText();
    }

    public DonationMethod getSelectedMethod() {
        return (DonationMethod) methodCombo.getSelectedItem();
    }

    public PaymentProvider getSelectedProvider() {
        return (PaymentProvider) providerCombo.getSelectedItem();
    }

    public String getItemDescription() {
        return itemDescriptionField.getText();
    }

    public String getCheckNumber() {
        return checkNumberField.getText();
    }

    public String getDedication() {
        return dedicationField.getText();
    }

    public boolean isCoverFeesSelected() {
        return coverFeesCheckBox.isSelected();
    }

    public boolean isEmployerMatchSelected() {
        return employerMatchCheckBox.isSelected();
    }

    public void addDonateListener(ActionListener listener) {
        donateButton.addActionListener(listener);
    }

    public void addRefreshListener(ActionListener listener) {
        refreshButton.addActionListener(listener);
    }

    public void showHistory(List<Donation> donations) {
        historyTableModel.setRowCount(0);
        for (Donation donation : donations) {
            historyTableModel.addRow(new Object[]{
                    donation.getId(),
                    donation.getCreatedAt(),
                    donation.getMethod().getLabel(),
                    donation.getFinalAmount(),
                    donation.getStatus(),
                    donation.getReference()
            });
        }
    }

    public void showReceipt(String receiptText) {
        receiptArea.setText(receiptText);
        receiptArea.setCaretPosition(0);
    }

    public void showSuccess(String message) {
        JOptionPane.showMessageDialog(this, message, "Donation successful", JOptionPane.INFORMATION_MESSAGE);
    }

    public void showWarning(String message) {
        JOptionPane.showMessageDialog(this, message, "Invalid input", JOptionPane.WARNING_MESSAGE);
    }

    public void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public void clearForm() {
        amountField.setText("");
        itemDescriptionField.setText("");
        checkNumberField.setText("");
        dedicationField.setText("");
        coverFeesCheckBox.setSelected(false);
        employerMatchCheckBox.setSelected(false);
    }
}