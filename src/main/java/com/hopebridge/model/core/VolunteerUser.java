package com.hopebridge.model.core;

import java.util.List;

public class VolunteerUser extends User {
    private static final List<SystemModule> MODULES = List.of(
            SystemModule.EVENTS,
            SystemModule.VOLUNTEERS,
            SystemModule.COMMUNICATION
    );

    @Override
    public Role getRole() {
        return Role.VOLUNTEER;
    }

    @Override
    public List<SystemModule> getVisibleModules() {
        return MODULES;
    }
}
