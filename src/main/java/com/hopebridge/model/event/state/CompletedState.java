package com.hopebridge.model.event.state;

import com.hopebridge.model.event.EventLifecycleStatus;

/** Final state: no editing or registration; attendance is still allowed by EventService. */
public class CompletedState extends BaseEventState {

    /** Return EventLifecycleStatus.COMPLETED. */
    @Override
    public EventLifecycleStatus getStatus() {
        return EventLifecycleStatus.COMPLETED;
    }
}
