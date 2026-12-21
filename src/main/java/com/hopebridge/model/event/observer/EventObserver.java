package com.hopebridge.model.event.observer;

import com.hopebridge.model.event.Event;

import java.util.List;

public interface EventObserver {
    /**
     * registeredUserIds is supplied by EventService because observers may not read event_registrations.
     */
    void update(Event event, EventChangeType changeType, List<Integer> registeredUserIds);
}
