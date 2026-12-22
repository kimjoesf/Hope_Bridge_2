package com.hopebridge.model.event.state;

import com.hopebridge.model.event.Event;
import com.hopebridge.model.event.EventLifecycleStatus;

public class PublishedState extends BaseEventState {

    @Override
    public void cancel(Event event) {
        event.setState(new CancelledState());
    }

    @Override
    public void complete(Event event) {
        event.setState(new CompletedState());
    }

    @Override
    public boolean canEdit() {
        return true;
    }

    @Override
    public boolean canRegister() {
        return true;
    }

    @Override
    public EventLifecycleStatus getStatus() {
        return EventLifecycleStatus.PUBLISHED;
    }
}
