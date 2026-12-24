package com.hopebridge.controller.volunteer;

import com.hopebridge.app.Session;
import com.hopebridge.model.core.LookupType;
import com.hopebridge.model.core.User;
import com.hopebridge.model.event.Event;
import com.hopebridge.model.volunteer.VolunteerAssignment;
import com.hopebridge.model.volunteer.command.AssignVolunteerCommand;
import com.hopebridge.model.volunteer.command.CommandManager;
import com.hopebridge.model.volunteer.command.RemoveAssignmentCommand;
import com.hopebridge.model.volunteer.VolunteerHour;
import com.hopebridge.model.volunteer.VolunteerProfile;
import com.hopebridge.service.core.LookupService;
import com.hopebridge.service.volunteer.VolunteerService;
import com.hopebridge.shared.EventCatalog;
import com.hopebridge.shared.LookupCatalog;
import com.hopebridge.shared.NotificationSender;
import com.hopebridge.view.volunteer.VolunteerModulePanel;

import javax.swing.JOptionPane;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;

/** Connects the volunteer panel to volunteer, event, and notification services. */
public class VolunteerController {
    private final VolunteerModulePanel panel;
    private final VolunteerService volunteerService;
    private final EventCatalog eventCatalog;
    private final NotificationSender notificationSender;
    private final User currentUser;
    private final boolean admin;
    private final CommandManager commandManager = new CommandManager();

    public VolunteerController(VolunteerModulePanel panel, VolunteerService volunteerService,
                               EventCatalog eventCatalog, NotificationSender notificationSender, Session session) {
        this(panel, volunteerService, eventCatalog, notificationSender, new LookupService(), session);
    }

    public VolunteerController(VolunteerModulePanel panel, VolunteerService volunteerService,
                               EventCatalog eventCatalog, NotificationSender notificationSender,
                               LookupCatalog lookupCatalog, Session session) {
        this.panel = panel;
        this.volunteerService = volunteerService;
        this.eventCatalog = eventCatalog;
        this.notificationSender = notificationSender;
        this.currentUser = session.getCurrentUser()
                .orElseThrow(() -> new IllegalStateException("A user must be logged in to open the Volunteers tab"));
        this.admin = currentUser.isAdmin();

        panel.setAdminMode(admin);
        panel.setLookupOptions(
                lookupCatalog.getActiveItems(LookupType.SKILL),
                lookupCatalog.getActiveItems(LookupType.AVAILABILITY_SLOT));
        panel.setEvents(eventCatalog.listPublishedEvents());
        registerListeners();
        refresh();
        if (!admin) {
            panel.showProfile(volunteerService.ensureProfile(currentUser.getId()));
        }
    }

    private void registerListeners() {
        panel.addSaveProfileListener(event -> saveProfile());
        panel.addRefreshListener(event -> refreshSafely());
        panel.addCompleteAssignmentListener(event -> completeAssignment());
        panel.addRemoveAssignmentListener(event -> removeAssignment());
        panel.addUndoLastActionListener(event -> undoLastAction());
        panel.addLogHoursListener(event -> logHours());
        panel.addCertificateListener(event -> showCertificate());
        panel.addAssignListener(event -> assignVolunteer());
        panel.addApprovalListener(event -> toggleApproval());
        panel.setUndoEnabled(commandManager.canUndo());
    }

    private void refreshSafely() {
        runSafely(this::refresh);
    }

    private void refresh() {
        if (admin) {
            panel.showAssignments(volunteerService.listAssignments());
            panel.showHours(volunteerService.listHours());
        } else {
            int userId = currentUser.getId();
            panel.showAssignments(volunteerService.listAssignmentsForVolunteer(userId));
            panel.showHours(volunteerService.listHoursForVolunteer(userId));
        }
    }

    private void saveProfile() {
        runSafely(() -> {
            if (admin) {
                throw new IllegalStateException("Only volunteers can update their profile");
            }
            VolunteerProfile profile = new VolunteerProfile(
                    currentUser.getId(),
                    panel.getSelectedSkillIds(),
                    panel.getSelectedAvailabilityIds(),
                    panel.getProfileNotes());
            volunteerService.saveProfile(profile);
            panel.showProfile(profile);
            showMessage("Volunteer profile saved.", JOptionPane.INFORMATION_MESSAGE);
        });
    }

    private void completeAssignment() {
        runSafely(() -> {
            if (admin) {
                throw new IllegalStateException("Only volunteers can complete their own assignments");
            }
            int assignmentId = panel.getSelectedAssignmentId();
            if (assignmentId < 1) {
                throw new IllegalArgumentException("Select an assignment first");
            }
            volunteerService.completeAssignment(assignmentId);
            refresh();
        });
    }

    private void logHours() {
        runSafely(() -> {
            if (admin) {
                throw new IllegalStateException("Only volunteers can log their own hours");
            }
            VolunteerHour hour = new VolunteerHour();
            hour.setVolunteerId(currentUser.getId());
            int eventId = panel.getSelectedLogEventId();
            hour.setEventId(eventId == 0 ? null : eventId);
            hour.setWorkDate(LocalDate.parse(panel.getWorkDateText().trim()));
            hour.setHours(new BigDecimal(panel.getHoursText().trim()));
            hour.setNote(panel.getHourNoteText());
            volunteerService.logHours(hour);
            panel.clearHourForm();
            refresh();
            showMessage("Volunteer hours logged for approval.", JOptionPane.INFORMATION_MESSAGE);
        });
    }

    private void showCertificate() {
        runSafely(() -> {
            String certificate = volunteerService.generateCertificateText(
                    currentUser.getId(), currentUser.getFullName());
            JOptionPane.showMessageDialog(panel, certificate, "Volunteer Service Certificate",
                    JOptionPane.INFORMATION_MESSAGE);
        });
    }

    private void assignVolunteer() {
        runSafely(() -> {
            if (!admin) {
                throw new IllegalStateException("Only administrators can assign volunteers");
            }
            int volunteerId = Integer.parseInt(panel.getVolunteerIdText().trim());
            int eventId = panel.getSelectedAssignmentEventId();
            if (eventId < 1) {
                throw new IllegalArgumentException("Select a published event first");
            }
            String task = panel.getTaskText();
            AssignVolunteerCommand command =
                    new AssignVolunteerCommand(volunteerService, volunteerId, eventId, task);
            commandManager.run(command);
            panel.setUndoEnabled(commandManager.canUndo());
            VolunteerAssignment assignment = command.getCreatedAssignment();
            notificationSender.sendToUser(assignment.getVolunteerId(), "Volunteer assignment",
                    "You have been assigned to event " + eventId + ": " + task);
            panel.clearAssignmentForm();
            refresh();
            showMessage("Volunteer assigned.", JOptionPane.INFORMATION_MESSAGE);
        });
    }

    private void removeAssignment() {
        runSafely(() -> {
            if (!admin) {
                throw new IllegalStateException("Only administrators can remove volunteer assignments");
            }
            int assignmentId = panel.getSelectedAssignmentId();
            if (assignmentId < 1) {
                throw new IllegalArgumentException("Select an assignment first");
            }
            commandManager.run(new RemoveAssignmentCommand(volunteerService, assignmentId));
            panel.setUndoEnabled(commandManager.canUndo());
            refresh();
            showMessage("Volunteer assignment removed.", JOptionPane.INFORMATION_MESSAGE);
        });
    }

    private void undoLastAction() {
        runSafely(() -> {
            if (!admin) {
                throw new IllegalStateException("Only administrators can undo assignment actions");
            }
            if (!commandManager.undoLast()) {
                showMessage("There is no assignment action to undo.", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            panel.setUndoEnabled(commandManager.canUndo());
            refresh();
            showMessage("Last assignment action undone.", JOptionPane.INFORMATION_MESSAGE);
        });
    }

    private void toggleApproval() {
        runSafely(() -> {
            if (!admin) {
                throw new IllegalStateException("Only administrators can approve volunteer hours");
            }
            int hourId = panel.getSelectedHourId();
            if (hourId < 1) {
                throw new IllegalArgumentException("Select a volunteer hours entry first");
            }
            volunteerService.setHoursApproved(hourId, !panel.isSelectedHourApproved());
            refresh();
        });
    }

    private void runSafely(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showMessage(ex.getMessage(), JOptionPane.WARNING_MESSAGE);
        } catch (DateTimeException ex) {
            showMessage("Enter the work date using yyyy-MM-dd.", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void showMessage(String message, int messageType) {
        JOptionPane.showMessageDialog(panel, message, "Volunteers", messageType);
    }
}
