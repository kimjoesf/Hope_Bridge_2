package com.hopebridge.model.event.observer;

import com.hopebridge.model.event.Event;
import com.hopebridge.shared.NotificationSender;

import java.util.List;

/** Notifies registered attendees about updates, cancellations and reminders. */
public class AttendeeNotifier implements EventObserver {
    private final NotificationSender notificationSender;

    public AttendeeNotifier(NotificationSender notificationSender) {
        this.notificationSender = notificationSender;
    }

    /**
     * Ignore PUBLISHED or events with no registered users (a new event has no attendees yet).
     * Otherwise notificationSender.sendToUsers(registeredUserIds, subject, body).
     */
    @Override
    public void update(Event event, EventChangeType changeType, List<Integer> registeredUserIds) {
        if (changeType == EventChangeType.PUBLISHED || registeredUserIds.isEmpty()) {
            return;
        }
        String subject = switch (changeType) {
            case UPDATED -> "Event Updated: " + event.getTitle();
            case CANCELLED -> "Event Cancelled: " + event.getTitle();
            case REMINDER -> "Event Reminder: " + event.getTitle();
            default -> "Event: " + event.getTitle();
        };
        String body = event.getTitle() + " on " + event.getStartsAt() + " at " + event.getLocation() + ".";
        notificationSender.sendToUsers(registeredUserIds, subject, body);
    }
}
