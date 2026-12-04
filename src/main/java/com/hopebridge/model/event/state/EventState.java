package com.hopebridge.model.event.state;

import com.hopebridge.model.event.Event;
import com.hopebridge.model.event.EventLifecycleStatus;

public interface EventState {
    void publish(Event event);

    void cancel(Event event);

    void complete(Event event);

    boolean canEdit();

    boolean canRegister();

    EventLifecycleStatus getStatus();
}
