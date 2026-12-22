package com.hopebridge.model.event.state;

import com.hopebridge.model.event.EventLifecycleStatus;

/** Final state: everything is rejected, so only the status is needed. */
public class CancelledState extends BaseEventState {

    @Override
    public EventLifecycleStatus getStatus() {
        return EventLifecycleStatus.CANCELLED;
    }
}
