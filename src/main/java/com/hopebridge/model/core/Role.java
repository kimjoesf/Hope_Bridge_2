package com.hopebridge.model.core;

public enum Role {
    ADMIN("Admin", false),
    DONOR("Donor", true),
    VOLUNTEER("Volunteer", true),
    BENEFICIARY("Beneficiary", true);

    private final String label;
    private final boolean selfRegistrable;

    Role(String label, boolean selfRegistrable) {
        this.label = label;
        this.selfRegistrable = selfRegistrable;
    }

    public String getLabel() {
        return label;
    }

    public boolean isSelfRegistrable() {
        return selfRegistrable;
    }
}
