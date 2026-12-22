package com.hopebridge.model.event.state;

import com.hopebridge.model.event.Event;
import com.hopebridge.model.event.EventLifecycleStatus;

public class DraftState extends BaseEventState {

    @Override
    public void publish(Event event) {
        event.setState(new PublishedState());
    }

    @Override
    public void cancel(Event event) {
        event.setState(new CancelledState());
    }

    @Override
    public boolean canEdit() {
        return true;
    }

    @Override
    public EventLifecycleStatus getStatus() {
        return EventLifecycleStatus.DRAFT;
    }
}
