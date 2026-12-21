package com.hopebridge.model.event.observer;

import com.hopebridge.model.event.Event;
import com.hopebridge.shared.NotificationSender;
import com.hopebridge.shared.VolunteerEventQueries;

import java.util.List;

/** Calls out volunteers for new events and tells assigned volunteers about changes. */
public class VolunteerCallout implements EventObserver {
    private final NotificationSender notificationSender;
    private final VolunteerEventQueries volunteerQueries;

    public VolunteerCallout(NotificationSender notificationSender, VolunteerEventQueries volunteerQueries) {
        this.notificationSender = notificationSender;
        this.volunteerQueries = volunteerQueries;
    }

    /**
     * PUBLISHED: send to volunteerQueries.listActiveVolunteerUserIds().
     * UPDATED / CANCELLED / REMINDER: send to volunteerQueries.findAssignedVolunteerIds(event.getId()).
     */
    @Override
    public void update(Event event, EventChangeType changeType, List<Integer> registeredUserIds) {
        List<Integer> volunteerIds = changeType == EventChangeType.PUBLISHED
            ? volunteerQueries.listActiveVolunteerUserIds()
            : volunteerQueries.findAssignedVolunteerIds(event.getId());
    if (volunteerIds.isEmpty()) {
        return;
    }
        String subject = switch (changeType) {
            case PUBLISHED -> "New Event: " + event.getTitle();
            case UPDATED -> "Event Updated: " + event.getTitle();
            case CANCELLED -> "Event Cancelled: " + event.getTitle();
            case REMINDER -> "Event Reminder: " + event.getTitle();
            default -> "Event: " + event.getTitle();
        };
        String body = event.getTitle() + " on " + event.getStartsAt() + " at " + event.getLocation() + ".";
        notificationSender.sendToUsers(volunteerIds, subject, body);
    }
}
