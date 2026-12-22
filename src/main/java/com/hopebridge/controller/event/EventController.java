package com.hopebridge.controller.event;

import com.hopebridge.app.Session;
import com.hopebridge.model.core.LookupType;
import com.hopebridge.model.event.Event;
import com.hopebridge.model.event.EventLifecycleStatus;
import com.hopebridge.model.event.EventRegistration;
import com.hopebridge.service.event.EventService;
import com.hopebridge.shared.LookupCatalog;
import com.hopebridge.view.event.EventModulePanel;

import javax.swing.JOptionPane;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

public class EventController {
    private final EventModulePanel view;
    private final EventService eventService;
    private final LookupCatalog lookupCatalog;
    private final Session session;

    /** Created on every login: wire listeners, apply role, load categories and events. */
    public EventController(EventModulePanel view, EventService eventService,
                           LookupCatalog lookupCatalog, Session session) {
        this.view = view;
        this.eventService = eventService;
        this.lookupCatalog = lookupCatalog;
        this.session = session;
        wireListeners();
        view.setAdminMode(session.isAdmin());
        loadCategories();
        refreshEvents();
    }

    private void wireListeners() {
        // Table selection: ignore the intermediate events Swing fires while the click is in progress
        view.addEventSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onEventSelected();
            }
        });
        // One handler per button
        view.addNewListener(e -> handleNew());
        view.addSaveListener(e -> handleSave());
        view.addPublishListener(e -> handlePublish());
        view.addCancelEventListener(e -> handleCancelEvent());
        view.addCompleteListener(e -> handleComplete());
        view.addReminderListener(e -> handleSendReminder());
        view.addRegisterListener(e -> handleRegister());
        view.addMarkAttendedListener(e -> handleMarkAttended());
    }

    /** LookupType.EVENT_CATEGORY active items. */
    private void loadCategories() {
        view.setCategories(lookupCatalog.getActiveItems(LookupType.EVENT_CATEGORY));
    }

    /** Admin: listAllEvents(). Others: listPublishedEvents(). Also refreshes registrations. */
    private void refreshEvents() {
        view.setEvents(session.isAdmin() ? eventService.listAllEvents() : eventService.listPublishedEvents());
        onEventSelected();
    }

    /** Admin: registrations of the selected event. Others: listRegistrationsForUser(current user). */
    private void refreshRegistrations() {
        if (session.isAdmin()) {
            int eventId = view.getSelectedEventId();
            view.setRegistrations(eventId == -1 ? List.of() : eventService.listRegistrations(eventId));
        } else {
            view.setRegistrations(eventService.listRegistrationsForUser(session.getCurrentUserId()));
        }
    }

    /** Fill the form and enable buttons from the event state (canEdit, canRegister, status). */
    private void onEventSelected() {
        refreshRegistrations();
        int eventId = view.getSelectedEventId();

        // Nothing selected: only Save (create a new event) is available
        if (eventId == -1) {
            view.setActionsEnabled(true, false, false, false, false, false);
            return;
        }

        // Event selected: show it and enable only the actions its state allows
        Event event = eventService.findById(eventId).orElse(null);
        if (event == null) {
            return;
        }
        view.showEventInForm(event);
        EventLifecycleStatus status = event.getLifecycleStatus();
        view.setActionsEnabled(
                event.canEdit(),
                status == EventLifecycleStatus.DRAFT,
                status == EventLifecycleStatus.DRAFT || status == EventLifecycleStatus.PUBLISHED,
                status == EventLifecycleStatus.PUBLISHED,
                status == EventLifecycleStatus.PUBLISHED,
                event.canRegister());
    }

    private void handleNew() {
        view.clearForm();
    }

    /** Create when no event is selected, otherwise update. */
    private void handleSave() {
        try {
            Event event = buildEventFromForm();
            int eventId = view.getSelectedEventId();
            if (eventId == -1) {
                event.setCreatedBy(session.getCurrentUserId());
                eventService.createEvent(event);
            } else {
                event.setId(eventId);
                eventService.updateEvent(event);
            }
            view.clearForm();
            refreshEvents();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError(ex);
        }
    }

    private void handlePublish() {
        try {
            eventService.publishEvent(view.getSelectedEventId());
            refreshEvents();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError(ex);
        }
    }

    private void handleCancelEvent() {
        // Cancelling notifies everyone and cannot be undone, so ask first
        int answer = JOptionPane.showConfirmDialog(view, "Cancel this event and notify everyone registered?",
                "Cancel event", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            eventService.cancelEvent(view.getSelectedEventId());
            refreshEvents();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError(ex);
        }
    }

    private void handleComplete() {
        try {
            eventService.completeEvent(view.getSelectedEventId());
            refreshEvents();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError(ex);
        }
    }

    private void handleSendReminder() {
        try {
            eventService.sendReminder(view.getSelectedEventId());
            JOptionPane.showMessageDialog(view, "Reminder sent to everyone registered.");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError(ex);
        }
    }

    /** Registers the current user and shows the ticket code. */
    private void handleRegister() {
        try {
            EventRegistration registration = eventService.register(view.getSelectedEventId(), session.getCurrentUserId());
            JOptionPane.showMessageDialog(view, "You are registered. Your ticket code: " + registration.getTicketCode());
            refreshEvents();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError(ex);
        }
    }

    private void handleMarkAttended() {
        try {
            int registrationId = view.getSelectedRegistrationId();
            if (registrationId == -1) {
                throw new IllegalArgumentException("Select a registration first");
            }
            eventService.markAttendance(registrationId, true);
            refreshRegistrations();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError(ex);
        }
    }

    /** Reads and parses the form fields (date, capacity); throws IllegalArgumentException on bad input. */
    private Event buildEventFromForm() {
        Event event = new Event();
        event.setTitle(view.getTitleText());
        event.setDescription(view.getDescriptionText());
        event.setCategoryId(view.getSelectedCategoryId());
        event.setLocation(view.getLocationText());

        // Date: ISO format such as 2026-12-31T18:00
        try {
            event.setStartsAt(LocalDateTime.parse(view.getStartsAtText().trim()));
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Start date must look like 2026-12-31T18:00");
        }

        // Capacity: whole number (the service checks it is positive)
        try {
            event.setCapacity(Integer.parseInt(view.getCapacityText().trim()));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Capacity must be a whole number");
        }
        return event;
    }

    /** IllegalArgumentException / IllegalStateException -> JOptionPane with the message. */
    private void showError(RuntimeException ex) {
        String title = ex instanceof IllegalArgumentException ? "Invalid input" : "Action not allowed";
        JOptionPane.showMessageDialog(view, ex.getMessage(), title, JOptionPane.WARNING_MESSAGE);
    }
}
