package com.hopebridge.model.event.observer;

import com.hopebridge.model.event.Event;

public interface EventSubject {
    void addObserver(EventObserver observer);

    void notifyObservers(Event event, EventChangeType changeType);
}
