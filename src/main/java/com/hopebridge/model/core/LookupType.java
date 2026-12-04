package com.hopebridge.model.core;

public enum LookupType {
    DONATION_CATEGORY("Donation Category", "donation_categories"),
    SKILL("Skill", "skills"),
    AVAILABILITY_SLOT("Availability Slot", "availability_slots"),
    EVENT_CATEGORY("Event Category", "event_categories"),
    BENEFICIARY_NEED("Beneficiary Need", "beneficiary_needs");

    private final String label;
    private final String tableName;

    LookupType(String label, String tableName) {
        this.label = label;
        this.tableName = tableName;
    }

    public String getLabel() {
        return label;
    }

    public String getTableName() {
        return tableName;
    }
}
