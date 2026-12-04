package com.hopebridge.model.core;

import java.util.List;

public class AdminUser extends User {
    private static final List<SystemModule> MODULES = List.of(
            SystemModule.DONATIONS,
            SystemModule.EVENTS,
            SystemModule.VOLUNTEERS,
            SystemModule.BENEFICIARIES,
            SystemModule.COMMUNICATION
    );

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }

    @Override
    public List<SystemModule> getVisibleModules() {
        return MODULES;
    }
}
