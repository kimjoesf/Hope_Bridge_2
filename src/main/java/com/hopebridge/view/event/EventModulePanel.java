package com.hopebridge.view.event;

import com.hopebridge.model.core.LookupItem;
import com.hopebridge.model.event.Event;
import com.hopebridge.model.event.EventRegistration;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

/**
 * Root panel of the Events module. One screen:
 * events table (top), event form + action buttons (middle), registrations table (bottom).
 * For non-admins the registrations table shows their own tickets.
 */
public class EventModulePanel extends JPanel {
    private DefaultTableModel eventsModel;
    private JTable eventsTable;

    private JPanel formPanel;
    private JTextField titleField;
    private JTextArea descriptionArea;
    private JComboBox<String> categoryCombo;
    private final List<Integer> categoryIds = new ArrayList<>();
    private JTextField locationField;
    private JTextField startsAtField;
    private JTextField capacityField;

    private JButton newButton;
    private JButton saveButton;
    private JButton publishButton;
    private JButton cancelEventButton;
    private JButton completeButton;
    private JButton reminderButton;
    private JButton registerButton;
    private JButton markAttendedButton;

    private DefaultTableModel registrationsModel;
    private JTable registrationsTable;

    /** Builds all components and layout. No services, no SQL. */
    public EventModulePanel() {
        super(new BorderLayout(5, 5));

        // Events table (read-only cells)
        eventsModel = readOnlyModel("ID", "Title", "Date", "Location", "Seats left", "Status");
        eventsTable = new JTable(eventsModel);
        add(new JScrollPane(eventsTable), BorderLayout.CENTER);

        // Event form: one label + field per row
        titleField = new JTextField();
        descriptionArea = new JTextArea(2, 20);
        categoryCombo = new JComboBox<>();
        locationField = new JTextField();
        startsAtField = new JTextField();
        startsAtField.setToolTipText("Format: 2026-12-31T18:00");
        capacityField = new JTextField();
        formPanel = new JPanel(new GridLayout(0, 2, 5, 5));
        formPanel.add(new JLabel("Title:"));
        formPanel.add(titleField);
        formPanel.add(new JLabel("Description:"));
        formPanel.add(new JScrollPane(descriptionArea));
        formPanel.add(new JLabel("Category:"));
        formPanel.add(categoryCombo);
        formPanel.add(new JLabel("Location:"));
        formPanel.add(locationField);
        formPanel.add(new JLabel("Starts at (yyyy-MM-ddTHH:mm):"));
        formPanel.add(startsAtField);
        formPanel.add(new JLabel("Capacity:"));
        formPanel.add(capacityField);

        // Action buttons in one row
        newButton = new JButton("New");
        saveButton = new JButton("Save");
        publishButton = new JButton("Publish");
        cancelEventButton = new JButton("Cancel event");
        completeButton = new JButton("Complete");
        reminderButton = new JButton("Send reminder");
        registerButton = new JButton("Register");
        markAttendedButton = new JButton("Mark attended");
        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttonsPanel.add(newButton);
        buttonsPanel.add(saveButton);
        buttonsPanel.add(publishButton);
        buttonsPanel.add(cancelEventButton);
        buttonsPanel.add(completeButton);
        buttonsPanel.add(reminderButton);
        buttonsPanel.add(registerButton);
        buttonsPanel.add(markAttendedButton);

        // Registrations table (read-only cells), fixed height
        registrationsModel = readOnlyModel("ID", "Event ID", "User ID", "Ticket code", "Attended");
        registrationsTable = new JTable(registrationsModel);
        JScrollPane registrationsScroll = new JScrollPane(registrationsTable);
        registrationsScroll.setPreferredSize(new Dimension(0, 130));

        // Bottom area: form, buttons, registrations stacked vertically
        JPanel bottom = new JPanel(new BorderLayout(5, 5));
        bottom.add(formPanel, BorderLayout.NORTH);
        bottom.add(buttonsPanel, BorderLayout.CENTER);
        bottom.add(registrationsScroll, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    // ---------- Events table ----------

    /** Columns: id, title, date, location, seats left, status. */
    public void setEvents(List<Event> events) {
        eventsModel.setRowCount(0);
        for (Event event : events) {
            eventsModel.addRow(new Object[]{
                    event.getId(),
                    event.getTitle(),
                    event.getStartsAt(),
                    event.getLocation(),
                    event.getSeatsLeft(),
                    event.getLifecycleStatus()
            });
        }
    }

    /** Returns the selected event id, or -1 when nothing is selected. */
    public int getSelectedEventId() {
        int row = eventsTable.getSelectedRow();
        return row < 0 ? -1 : (int) eventsModel.getValueAt(row, 0);
    }

    // ---------- Event form ----------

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
        if (index < 0) {
            throw new IllegalArgumentException("Category is required");
        }
        return categoryIds.get(index);
    }

    public String getTitleText() {
        return titleField.getText();
    }

    public String getDescriptionText() {
        return descriptionArea.getText();
    }

    public String getLocationText() {
        return locationField.getText();
    }

    /** Expected format yyyy-MM-ddTHH:mm, parsed by the controller. */
    public String getStartsAtText() {
        return startsAtField.getText();
    }

    public String getCapacityText() {
        return capacityField.getText();
    }

    public void showEventInForm(Event event) {
        titleField.setText(event.getTitle());
        descriptionArea.setText(event.getDescription());
        categoryCombo.setSelectedIndex(categoryIds.indexOf(event.getCategoryId()));
        locationField.setText(event.getLocation());
        startsAtField.setText(String.valueOf(event.getStartsAt()));
        capacityField.setText(String.valueOf(event.getCapacity()));
    }

    /** Empties the form and deselects the event, so Save creates a new one. */
    public void clearForm() {
        eventsTable.clearSelection();
        titleField.setText("");
        descriptionArea.setText("");
        locationField.setText("");
        startsAtField.setText("");
        capacityField.setText("");
    }

    // ---------- Registrations table ----------

    /** Columns: id, event id, user id, ticket code, attended. */
    public void setRegistrations(List<EventRegistration> registrations) {
        registrationsModel.setRowCount(0);
        for (EventRegistration registration : registrations) {
            registrationsModel.addRow(new Object[]{
                    registration.getId(),
                    registration.getEventId(),
                    registration.getUserId(),
                    registration.getTicketCode(),
                    registration.isAttended() ? "Yes" : "No"
            });
        }
    }

    /** Returns the selected registration id, or -1 when nothing is selected. */
    public int getSelectedRegistrationId() {
        int row = registrationsTable.getSelectedRow();
        return row < 0 ? -1 : (int) registrationsModel.getValueAt(row, 0);
    }

    // ---------- Role and state driven visibility ----------

    /** Admin sees the form and management buttons; others see only Register. */
    public void setAdminMode(boolean admin) {
        formPanel.setVisible(admin);
        newButton.setVisible(admin);
        saveButton.setVisible(admin);
        publishButton.setVisible(admin);
        cancelEventButton.setVisible(admin);
        completeButton.setVisible(admin);
        reminderButton.setVisible(admin);
        markAttendedButton.setVisible(admin);
        registerButton.setVisible(!admin);
    }

    public void setActionsEnabled(boolean save, boolean publish, boolean cancel,
                                  boolean complete, boolean remind, boolean register) {
        saveButton.setEnabled(save);
        publishButton.setEnabled(publish);
        cancelEventButton.setEnabled(cancel);
        completeButton.setEnabled(complete);
        reminderButton.setEnabled(remind);
        registerButton.setEnabled(register);
    }

    // ---------- Listener registration ----------

    public void addEventSelectionListener(ListSelectionListener listener) {
        eventsTable.getSelectionModel().addListSelectionListener(listener);
    }

    public void addNewListener(ActionListener listener) {
        newButton.addActionListener(listener);
    }

    public void addSaveListener(ActionListener listener) {
        saveButton.addActionListener(listener);
    }

    public void addPublishListener(ActionListener listener) {
        publishButton.addActionListener(listener);
    }

    public void addCancelEventListener(ActionListener listener) {
        cancelEventButton.addActionListener(listener);
    }

    public void addCompleteListener(ActionListener listener) {
        completeButton.addActionListener(listener);
    }

    public void addReminderListener(ActionListener listener) {
        reminderButton.addActionListener(listener);
    }

    public void addRegisterListener(ActionListener listener) {
        registerButton.addActionListener(listener);
    }

    public void addMarkAttendedListener(ActionListener listener) {
        markAttendedButton.addActionListener(listener);
    }
}
