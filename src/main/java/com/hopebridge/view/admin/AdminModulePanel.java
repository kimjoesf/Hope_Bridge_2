package com.hopebridge.view.admin;

import com.hopebridge.model.core.SystemModule;
import com.hopebridge.model.core.User;
import com.hopebridge.model.donation.Payment;
import com.hopebridge.model.donation.PaymentStatus;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class AdminModulePanel extends JPanel {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final JLabel usersValue = new JLabel();
    private final JLabel donationsValue = new JLabel();
    private final JLabel donationTotalValue = new JLabel();
    private final JLabel paymentsValue = new JLabel();
    private final JLabel eventsValue = new JLabel();
    private final JLabel volunteersValue = new JLabel();
    private final JLabel beneficiariesValue = new JLabel();
    private final JLabel aidValue = new JLabel();
    private final JButton refreshDashboardButton = new JButton("Refresh");

    private final DefaultTableModel usersModel = readOnlyModel("ID", "Name", "Email", "Role", "Status");
    private final JTable usersTable = new JTable(usersModel);
    private final JButton activateButton = new JButton("Activate");
    private final JButton deactivateButton = new JButton("Deactivate");
    private final JButton refreshUsersButton = new JButton("Refresh");

    private final DefaultTableModel paymentsModel = readOnlyModel("ID", "Donation", "Provider", "Amount", "Status", "Reference", "Date");
    private final JTable paymentsTable = new JTable(paymentsModel);
    private final JComboBox<PaymentStatus> statusCombo = new JComboBox<>(PaymentStatus.values());
    private final JButton updateStatusButton = new JButton("Update status");
    private final JButton refreshPaymentsButton = new JButton("Refresh");

    private final Map<SystemModule, JCheckBox> moduleBoxes = new EnumMap<>(SystemModule.class);
    private final JButton saveModulesButton = new JButton("Save");

    public AdminModulePanel() {
        super(new BorderLayout());
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Dashboard", buildDashboardTab());
        tabs.addTab("Users", buildUsersTab());
        tabs.addTab("Payments", buildPaymentsTab());
        tabs.addTab("Modules", buildModulesTab());
        add(tabs, BorderLayout.CENTER);
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JPanel buildDashboardTab() {
        JPanel grid = new JPanel(new GridLayout(0, 2, 16, 12));
        addStat(grid, "Users", usersValue);
        addStat(grid, "Donations", donationsValue);
        addStat(grid, "Completed donations total", donationTotalValue);
        addStat(grid, "Payments", paymentsValue);
        addStat(grid, "Events", eventsValue);
        addStat(grid, "Volunteers", volunteersValue);
        addStat(grid, "Beneficiaries", beneficiariesValue);
        addStat(grid, "Aid distributions", aidValue);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottom.add(refreshDashboardButton);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        panel.add(grid, BorderLayout.NORTH);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private void addStat(JPanel grid, String name, JLabel value) {
        grid.add(new JLabel(name + ":"));
        value.setFont(value.getFont().deriveFont(Font.BOLD, 14f));
        grid.add(value);
    }

    private JPanel buildUsersTab() {
        usersTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(activateButton);
        buttons.add(deactivateButton);
        buttons.add(refreshUsersButton);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(new JScrollPane(usersTable), BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildPaymentsTab() {
        paymentsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(new JLabel("New status:"));
        buttons.add(statusCombo);
        buttons.add(updateStatusButton);
        buttons.add(refreshPaymentsButton);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(new JScrollPane(paymentsTable), BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildModulesTab() {
        JPanel boxes = new JPanel();
        boxes.setLayout(new BoxLayout(boxes, BoxLayout.Y_AXIS));
        boxes.add(new JLabel("Untick a module to hide its tab from every user."));
        for (SystemModule module : SystemModule.values()) {
            JCheckBox box = new JCheckBox(module.getLabel());
            moduleBoxes.put(module, box);
            boxes.add(box);
        }

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottom.add(saveModulesButton);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        panel.add(boxes, BorderLayout.NORTH);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    public void showDashboard(int users, int donations, BigDecimal donationTotal, int payments, int events,
                              int volunteers, int beneficiaries, int aidDistributions) {
        usersValue.setText(String.valueOf(users));
        donationsValue.setText(String.valueOf(donations));
        donationTotalValue.setText(donationTotal.setScale(2, RoundingMode.HALF_UP).toPlainString());
        paymentsValue.setText(String.valueOf(payments));
        eventsValue.setText(String.valueOf(events));
        volunteersValue.setText(String.valueOf(volunteers));
        beneficiariesValue.setText(String.valueOf(beneficiaries));
        aidValue.setText(String.valueOf(aidDistributions));
    }

    public void showUsers(List<User> users) {
        usersModel.setRowCount(0);
        for (User user : users) {
            usersModel.addRow(new Object[]{
                    user.getId(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getRole().getLabel(),
                    user.isActive() ? "Active" : "Deactivated"
            });
        }
    }

    public int getSelectedUserId() {
        int row = usersTable.getSelectedRow();
        return row < 0 ? 0 : (Integer) usersModel.getValueAt(row, 0);
    }

    public void showPayments(List<Payment> payments) {
        paymentsModel.setRowCount(0);
        for (Payment payment : payments) {
            paymentsModel.addRow(new Object[]{
                    payment.getId(),
                    payment.getDonationId(),
                    payment.getProvider().getLabel(),
                    payment.getAmount(),
                    payment.getStatus(),
                    payment.getTransactionReference(),
                    payment.getCreatedAt() == null ? "" : payment.getCreatedAt().format(DATE_FORMAT)
            });
        }
    }

    public int getSelectedPaymentId() {
        int row = paymentsTable.getSelectedRow();
        return row < 0 ? 0 : (Integer) paymentsModel.getValueAt(row, 0);
    }

    public PaymentStatus getSelectedStatus() {
        return (PaymentStatus) statusCombo.getSelectedItem();
    }

    public void showModules(Map<SystemModule, Boolean> enabled) {
        for (SystemModule module : SystemModule.values()) {
            moduleBoxes.get(module).setSelected(enabled.get(module));
        }
    }

    public Map<SystemModule, Boolean> getModules() {
        Map<SystemModule, Boolean> enabled = new EnumMap<>(SystemModule.class);
        for (SystemModule module : SystemModule.values()) {
            enabled.put(module, moduleBoxes.get(module).isSelected());
        }
        return enabled;
    }

    public void addRefreshDashboardListener(ActionListener listener) {
        refreshDashboardButton.addActionListener(listener);
    }

    public void addActivateListener(ActionListener listener) {
        activateButton.addActionListener(listener);
    }

    public void addDeactivateListener(ActionListener listener) {
        deactivateButton.addActionListener(listener);
    }

    public void addRefreshUsersListener(ActionListener listener) {
        refreshUsersButton.addActionListener(listener);
    }

    public void addUpdateStatusListener(ActionListener listener) {
        updateStatusButton.addActionListener(listener);
    }

    public void addRefreshPaymentsListener(ActionListener listener) {
        refreshPaymentsButton.addActionListener(listener);
    }

    public void addSaveModulesListener(ActionListener listener) {
        saveModulesButton.addActionListener(listener);
    }

    public void showInfo(String message) {
        JOptionPane.showMessageDialog(this, message, "Administration", JOptionPane.INFORMATION_MESSAGE);
    }

    public void showWarning(String message) {
        JOptionPane.showMessageDialog(this, message, "Administration", JOptionPane.WARNING_MESSAGE);
    }

    public void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
