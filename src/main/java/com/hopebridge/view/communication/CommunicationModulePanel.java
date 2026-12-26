package com.hopebridge.view.communication;

import com.hopebridge.model.communication.Notification;
import com.hopebridge.model.core.Role;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class CommunicationModulePanel extends JPanel {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String[] RECIPIENT_LABELS = {"All users", "Donors", "Volunteers", "Beneficiaries", "Admins"};
    private static final Role[] RECIPIENT_ROLES = {null, Role.DONOR, Role.VOLUNTEER, Role.BENEFICIARY, Role.ADMIN};
    private static final int STATUS_COLUMN = 3;

    private final JTabbedPane tabs = new JTabbedPane();
    private final JPanel broadcastTab;
    private final DefaultTableModel inboxModel;
    private final JTable inboxTable;
    private final List<Integer> notificationIds = new ArrayList<>();
    private final JTextArea messageArea = new JTextArea(10, 50);
    private final JLabel unreadLabel = new JLabel();
    private final JButton refreshButton = new JButton("Refresh");
    private final JButton markAllReadButton = new JButton("Mark all as read");

    private final JComboBox<String> recipientCombo = new JComboBox<>(RECIPIENT_LABELS);
    private final JTextField subjectField = new JTextField(30);
    private final JTextArea broadcastBodyArea = new JTextArea(8, 40);
    private final JButton sendButton = new JButton("Send");

    public CommunicationModulePanel() {
        super(new BorderLayout());
        inboxModel = new DefaultTableModel(new String[]{"Received", "Channel", "Subject", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        inboxTable = new JTable(inboxModel);
        inboxTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        inboxTable.setFillsViewportHeight(true);
        inboxTable.getColumnModel().getColumn(0).setPreferredWidth(130);
        inboxTable.getColumnModel().getColumn(1).setPreferredWidth(90);
        inboxTable.getColumnModel().getColumn(2).setPreferredWidth(360);
        inboxTable.getColumnModel().getColumn(3).setPreferredWidth(70);

        messageArea.setEditable(false);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        tabs.addTab("Inbox", buildInboxTab());
        broadcastTab = buildBroadcastTab();
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildInboxTab() {
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        toolbar.add(unreadLabel);
        toolbar.add(refreshButton);
        toolbar.add(markAllReadButton);

        JScrollPane messageScroll = new JScrollPane(messageArea);
        messageScroll.setBorder(BorderFactory.createTitledBorder("Message"));
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(inboxTable), messageScroll);
        split.setResizeWeight(0.5);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(split, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildBroadcastTab() {
        broadcastBodyArea.setLineWrap(true);
        broadcastBodyArea.setWrapStyleWord(true);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        c.gridy = 0;
        form.add(new JLabel("Send to:"), c);
        c.gridx = 1;
        form.add(recipientCombo, c);

        c.gridx = 0;
        c.gridy = 1;
        form.add(new JLabel("Subject:"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(subjectField, c);

        c.gridx = 0;
        c.gridy = 2;
        c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel("Message:"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.BOTH;
        c.weightx = 1;
        c.weighty = 1;
        form.add(new JScrollPane(broadcastBodyArea), c);

        c.gridx = 1;
        c.gridy = 3;
        c.fill = GridBagConstraints.NONE;
        c.weighty = 0;
        c.anchor = GridBagConstraints.EAST;
        form.add(sendButton, c);

        JLabel hint = new JLabel("Each recipient gets the message in their own preferred channel: Email, SMS or Social Media.");
        hint.setBorder(BorderFactory.createEmptyBorder(0, 6, 6, 6));

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(hint, BorderLayout.NORTH);
        panel.add(form, BorderLayout.CENTER);
        return panel;
    }

    public void setBroadcastVisible(boolean visible) {
        int index = tabs.indexOfComponent(broadcastTab);
        if (visible && index < 0) {
            tabs.addTab("Broadcast", broadcastTab);
        } else if (!visible && index >= 0) {
            tabs.removeTabAt(index);
        }
    }

    public void showInbox(List<Notification> notifications) {
        inboxModel.setRowCount(0);
        notificationIds.clear();
        for (Notification notification : notifications) {
            notificationIds.add(notification.getId());
            inboxModel.addRow(new Object[]{
                    notification.getCreatedAt() == null ? "" : notification.getCreatedAt().format(DATE_FORMAT),
                    notification.getChannel().getLabel(),
                    notification.getSubject(),
                    notification.isRead() ? "Read" : "New"
            });
        }
        clearMessage();
    }

    public int getSelectedNotificationId() {
        int row = inboxTable.getSelectedRow();
        return row < 0 ? 0 : notificationIds.get(inboxTable.convertRowIndexToModel(row));
    }

    public void markSelectedAsRead() {
        int row = inboxTable.getSelectedRow();
        if (row >= 0) {
            inboxModel.setValueAt("Read", inboxTable.convertRowIndexToModel(row), STATUS_COLUMN);
        }
    }

    public void showMessage(Notification notification) {
        messageArea.setText(notification.getBody());
        messageArea.setCaretPosition(0);
    }

    public void clearMessage() {
        messageArea.setText("");
    }

    public void setUnreadCount(int unread) {
        unreadLabel.setText(unread == 1 ? "1 unread message" : unread + " unread messages");
    }

    public Role getBroadcastRole() {
        int index = recipientCombo.getSelectedIndex();
        return index < 0 ? null : RECIPIENT_ROLES[index];
    }

    public String getBroadcastSubject() {
        return subjectField.getText();
    }

    public String getBroadcastBody() {
        return broadcastBodyArea.getText();
    }

    public String getBroadcastRecipientLabel() {
        return (String) recipientCombo.getSelectedItem();
    }

    public void clearBroadcast() {
        subjectField.setText("");
        broadcastBodyArea.setText("");
        recipientCombo.setSelectedIndex(0);
    }

    public void addRowSelectionListener(ListSelectionListener listener) {
        inboxTable.getSelectionModel().addListSelectionListener(listener);
    }

    public void addRefreshListener(ActionListener listener) {
        refreshButton.addActionListener(listener);
    }

    public void addMarkAllReadListener(ActionListener listener) {
        markAllReadButton.addActionListener(listener);
    }

    public void addSendBroadcastListener(ActionListener listener) {
        sendButton.addActionListener(listener);
    }

    public void showInfo(String message) {
        JOptionPane.showMessageDialog(this, message, "Communication", JOptionPane.INFORMATION_MESSAGE);
    }

    public void showWarning(String message) {
        JOptionPane.showMessageDialog(this, message, "Invalid input", JOptionPane.WARNING_MESSAGE);
    }

    public void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
