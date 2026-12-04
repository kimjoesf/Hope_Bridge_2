package com.hopebridge.model.core;

import java.util.List;

public class BeneficiaryUser extends User {
    private static final List<SystemModule> MODULES = List.of(
            SystemModule.BENEFICIARIES,
            SystemModule.EVENTS,
            SystemModule.COMMUNICATION
    );

    @Override
    public Role getRole() {
        return Role.BENEFICIARY;
    }

    @Override
    public List<SystemModule> getVisibleModules() {
        return MODULES;
    }
}
