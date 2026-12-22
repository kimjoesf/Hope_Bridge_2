package com.hopebridge.model.event.state;

import com.hopebridge.model.event.Event;

/**
 * Default behavior shared by all states: every transition is rejected and nothing is allowed.
 * Each concrete state overrides only the operations that are valid for it.
 */
public abstract class BaseEventState implements EventState {

    @Override
    public void publish(Event event) {
        throw reject("published");
    }

    @Override
    public void cancel(Event event) {
        throw reject("cancelled");
    }

    @Override
    public void complete(Event event) {
        throw reject("completed");
    }

    @Override
    public boolean canEdit() {
        return false;
    }

    @Override
    public boolean canRegister() {
        return false;
    }

    private IllegalStateException reject(String action) {
        return new IllegalStateException("A " + getStatus() + " event cannot be " + action);
    }
}