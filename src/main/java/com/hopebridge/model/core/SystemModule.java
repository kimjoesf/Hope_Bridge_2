package com.hopebridge.model.core;

public enum SystemModule {
    DONATIONS("Donations"),
    EVENTS("Events"),
    VOLUNTEERS("Volunteers"),
    BENEFICIARIES("Beneficiaries"),
    COMMUNICATION("Communication");

    private final String label;

    SystemModule(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
