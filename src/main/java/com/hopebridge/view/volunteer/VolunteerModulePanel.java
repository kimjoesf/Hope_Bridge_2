package com.hopebridge.view.volunteer;

import com.hopebridge.model.core.LookupItem;
import com.hopebridge.model.event.Event;
import com.hopebridge.model.volunteer.VolunteerAssignment;
import com.hopebridge.model.volunteer.VolunteerHour;
import com.hopebridge.model.volunteer.VolunteerProfile;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JCheckBox;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Root panel of the Volunteers module. Contains no service or database logic. */
public class VolunteerModulePanel extends JPanel {
    private final JTabbedPane tabs = new JTabbedPane();
    private final JPanel profileTab = new JPanel(new BorderLayout(8, 8));
    private final JPanel skillsPanel = new JPanel(new GridLayout(0, 2, 4, 4));
    private final JPanel availabilityPanel = new JPanel(new GridLayout(0, 2, 4, 4));
    private final JTextArea profileNotes = new JTextArea(4, 30);
    private final JButton saveProfileButton = new JButton("Save profile");

    private final DefaultTableModel assignmentsModel = readOnlyModel(
            "ID", "Event ID", "Volunteer ID", "Task", "Status", "Assigned at");
    private final JTable assignmentsTable = new JTable(assignmentsModel);
    private final DefaultTableModel hoursModel = readOnlyModel(
            "ID", "Volunteer ID", "Event ID", "Work date", "Hours", "Approved", "Note");
    private final JTable hoursTable = new JTable(hoursModel);
    private final JComboBox<EventChoice> logEventCombo = new JComboBox<>();
    private final JComboBox<EventChoice> assignmentEventCombo = new JComboBox<>();
    private final JTextField workDateField = new JTextField(LocalDate.now().toString(), 10);
    private final JTextField hoursField = new JTextField(6);
    private final JTextField hourNoteField = new JTextField(24);
    private final JTextField volunteerIdField = new JTextField(8);
    private final JPanel logForm = new JPanel(new FlowLayout(FlowLayout.LEFT));

    private final JButton refreshButton = new JButton("Refresh");
    private final JButton completeAssignmentButton = new JButton("Complete assignment");
    private final JButton removeAssignmentButton = new JButton("Remove assignment");
    private final JButton undoAssignmentButton = new JButton("Undo last action");
    private final JButton logHoursButton = new JButton("Log hours");
    private final JButton certificateButton = new JButton("View certificate");
    private final JButton assignButton = new JButton("Assign volunteer");
    private final JTextField taskField = new JTextField(20);
    private final JButton approvalButton = new JButton("Toggle approval");
    private JPanel adminTab;
    private final List<JCheckBox> skillChoices = new ArrayList<>();
    private final List<JCheckBox> availabilityChoices = new ArrayList<>();

    public VolunteerModulePanel() {
        super(new BorderLayout());
        profileNotes.setLineWrap(true);
        profileNotes.setWrapStyleWord(true);
        profileTab.add(buildProfileForm(), BorderLayout.CENTER);
        profileTab.add(saveProfileButton, BorderLayout.SOUTH);
        tabs.addTab("My Profile", profileTab);
        tabs.addTab("Assignments & Hours", buildActivityTab());
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildProfileForm() {
        JPanel form = new JPanel(new GridLayout(0, 1, 6, 6));
        form.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        form.add(new JLabel("Skills"));
        form.add(new JScrollPane(skillsPanel));
        form.add(new JLabel("Availability"));
        form.add(new JScrollPane(availabilityPanel));
        form.add(new JLabel("Notes"));
        form.add(new JScrollPane(profileNotes));
        return form;
    }

    private JPanel buildActivityTab() {
        JPanel activity = new JPanel(new BorderLayout(6, 6));
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topBar.add(refreshButton);
        topBar.add(completeAssignmentButton);
        topBar.add(removeAssignmentButton);
        topBar.add(undoAssignmentButton);
        topBar.add(certificateButton);
        activity.add(topBar, BorderLayout.NORTH);

        JPanel tables = new JPanel(new GridLayout(2, 1, 6, 6));
        tables.add(new JScrollPane(assignmentsTable));
        tables.add(new JScrollPane(hoursTable));

        JPanel lower = new JPanel(new BorderLayout(6, 6));
        logForm.setBorder(BorderFactory.createTitledBorder("Log volunteer hours"));
        logForm.add(new JLabel("Event:"));
        logForm.add(logEventCombo);
        logForm.add(new JLabel("Work date (yyyy-MM-dd):"));
        logForm.add(workDateField);
        logForm.add(new JLabel("Hours:"));
        logForm.add(hoursField);
        logForm.add(new JLabel("Note:"));
        logForm.add(hourNoteField);
        logForm.add(logHoursButton);
        lower.add(logForm, BorderLayout.CENTER);
        lower.add(approvalButton, BorderLayout.EAST);

        activity.add(tables, BorderLayout.CENTER);
        activity.add(lower, BorderLayout.SOUTH);
        return activity;
    }

    private JPanel buildAdminTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
        form.setBorder(BorderFactory.createTitledBorder("Assign a volunteer to an event"));
        form.add(new JLabel("Volunteer user ID:"));
        form.add(volunteerIdField);
        form.add(new JLabel("Published event:"));
        form.add(assignmentEventCombo);
        form.add(new JLabel("Task:"));
        form.add(taskField);
        form.add(assignButton);
        panel.add(form, BorderLayout.NORTH);
        panel.add(new JLabel("Review and approve hours in the Assignments & Hours tab."),
                BorderLayout.CENTER);
        return panel;
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public void setLookupOptions(List<LookupItem> skills, List<LookupItem> availability) {
        replaceChoices(skillsPanel, skillChoices, skills);
        replaceChoices(availabilityPanel, availabilityChoices, availability);
    }

    private static void replaceChoices(JPanel panel, List<JCheckBox> choices, List<LookupItem> items) {
        panel.removeAll();
        choices.clear();
        for (LookupItem item : items) {
            JCheckBox choice = new JCheckBox(item.getName());
            choice.putClientProperty("lookupId", item.getId());
            choices.add(choice);
            panel.add(choice);
        }
        panel.revalidate();
        panel.repaint();
    }

    public List<Integer> getSelectedSkillIds() {
        return selectedIds(skillChoices);
    }

    public List<Integer> getSelectedAvailabilityIds() {
        return selectedIds(availabilityChoices);
    }

    private static List<Integer> selectedIds(List<JCheckBox> choices) {
        List<Integer> ids = new ArrayList<>();
        for (JCheckBox choice : choices) {
            if (choice.isSelected()) {
                ids.add((Integer) choice.getClientProperty("lookupId"));
            }
        }
        return ids;
    }

    public void showProfile(VolunteerProfile profile) {
        for (JCheckBox choice : skillChoices) {
            choice.setSelected(profile.getSkillIds().contains(choice.getClientProperty("lookupId")));
        }
        for (JCheckBox choice : availabilityChoices) {
            choice.setSelected(profile.getAvailabilitySlotIds().contains(choice.getClientProperty("lookupId")));
        }
        profileNotes.setText(profile.getNotes() == null ? "" : profile.getNotes());
    }

    public String getProfileNotes() {
        return profileNotes.getText();
    }

    public void setEvents(List<Event> events) {
        logEventCombo.removeAllItems();
        logEventCombo.addItem(new EventChoice(0, "General / no event"));
        assignmentEventCombo.removeAllItems();
        for (Event event : events) {
            EventChoice choice = new EventChoice(event.getId(), event.getTitle());
            logEventCombo.addItem(choice);
            assignmentEventCombo.addItem(choice);
        }
    }

    public int getSelectedLogEventId() {
        EventChoice choice = (EventChoice) logEventCombo.getSelectedItem();
        return choice == null || choice.id == 0 ? 0 : choice.id;
    }

    public int getSelectedAssignmentEventId() {
        EventChoice choice = (EventChoice) assignmentEventCombo.getSelectedItem();
        return choice == null ? -1 : choice.id;
    }

    public void showAssignments(List<VolunteerAssignment> assignments) {
        assignmentsModel.setRowCount(0);
        for (VolunteerAssignment assignment : assignments) {
            assignmentsModel.addRow(new Object[]{
                    assignment.getId(),
                    assignment.getEventId(),
                    assignment.getVolunteerId(),
                    assignment.getTask(),
                    assignment.getStatus(),
                    assignment.getAssignedAt()
            });
        }
    }

    public int getSelectedAssignmentId() {
        int row = assignmentsTable.getSelectedRow();
        return row < 0 ? -1 : (int) assignmentsModel.getValueAt(assignmentsTable.convertRowIndexToModel(row), 0);
    }

    public void showHours(List<VolunteerHour> hours) {
        hoursModel.setRowCount(0);
        for (VolunteerHour hour : hours) {
            hoursModel.addRow(new Object[]{
                    hour.getId(),
                    hour.getVolunteerId(),
                    hour.getEventId() == null ? "" : hour.getEventId(),
                    hour.getWorkDate(),
                    hour.getHours(),
                    hour.isApproved() ? "Yes" : "No",
                    hour.getNote()
            });
        }
    }

    public int getSelectedHourId() {
        int row = hoursTable.getSelectedRow();
        return row < 0 ? -1 : (int) hoursModel.getValueAt(hoursTable.convertRowIndexToModel(row), 0);
    }

    public boolean isSelectedHourApproved() {
        int row = hoursTable.getSelectedRow();
        return row >= 0 && "Yes".equals(hoursModel.getValueAt(hoursTable.convertRowIndexToModel(row), 5));
    }

    public String getWorkDateText() {
        return workDateField.getText();
    }

    public String getHoursText() {
        return hoursField.getText();
    }

    public String getHourNoteText() {
        return hourNoteField.getText();
    }

    public String getVolunteerIdText() {
        return volunteerIdField.getText();
    }

    public String getTaskText() {
        return taskField.getText();
    }

    public void clearHourForm() {
        workDateField.setText(LocalDate.now().toString());
        hoursField.setText("");
        hourNoteField.setText("");
    }

    public void clearAssignmentForm() {
        volunteerIdField.setText("");
        taskField.setText("");
    }

    public void setAdminMode(boolean admin) {
        if (admin && tabs.indexOfComponent(profileTab) >= 0) {
            tabs.remove(profileTab);
        } else if (!admin && tabs.indexOfComponent(profileTab) < 0) {
            tabs.insertTab("My Profile", null, profileTab, null, 0);
        }
        if (admin && adminTab == null) {
            adminTab = buildAdminTab();
            tabs.addTab("Volunteer Management", adminTab);
        } else if (!admin && adminTab != null) {
            tabs.remove(adminTab);
            adminTab = null;
        }
        saveProfileButton.setVisible(!admin);
        logForm.setVisible(!admin);
        logHoursButton.setVisible(!admin);
        logEventCombo.setVisible(!admin);
        workDateField.setVisible(!admin);
        hoursField.setVisible(!admin);
        hourNoteField.setVisible(!admin);
        completeAssignmentButton.setVisible(!admin);
        removeAssignmentButton.setVisible(admin);
        undoAssignmentButton.setVisible(admin);
        certificateButton.setVisible(!admin);
        approvalButton.setVisible(admin);
    }

    public void addSaveProfileListener(ActionListener listener) {
        saveProfileButton.addActionListener(listener);
    }

    public void addRefreshListener(ActionListener listener) {
        refreshButton.addActionListener(listener);
    }

    public void addCompleteAssignmentListener(ActionListener listener) {
        completeAssignmentButton.addActionListener(listener);
    }

    public void addRemoveAssignmentListener(ActionListener listener) {
        removeAssignmentButton.addActionListener(listener);
    }

    public void addUndoLastActionListener(ActionListener listener) {
        undoAssignmentButton.addActionListener(listener);
    }

    public void setUndoEnabled(boolean enabled) {
        undoAssignmentButton.setEnabled(enabled);
    }

    public void addLogHoursListener(ActionListener listener) {
        logHoursButton.addActionListener(listener);
    }

    public void addCertificateListener(ActionListener listener) {
        certificateButton.addActionListener(listener);
    }

    public void addAssignListener(ActionListener listener) {
        assignButton.addActionListener(listener);
    }

    public void addApprovalListener(ActionListener listener) {
        approvalButton.addActionListener(listener);
    }

    private static final class EventChoice {
        private final int id;
        private final String title;

        private EventChoice(int id, String title) {
            this.id = id;
            this.title = title;
        }

        @Override
        public String toString() {
            return title;
        }
    }
}
