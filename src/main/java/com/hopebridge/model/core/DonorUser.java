package com.hopebridge.model.core;

import java.util.List;

public class DonorUser extends User {
    private static final List<SystemModule> MODULES = List.of(
            SystemModule.DONATIONS,
            SystemModule.EVENTS,
            SystemModule.COMMUNICATION
    );

    @Override
    public Role getRole() {
        return Role.DONOR;
    }

    @Override
    public List<SystemModule> getVisibleModules() {
        return MODULES;
    }
}
