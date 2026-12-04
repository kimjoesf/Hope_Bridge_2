package com.hopebridge.model.donation;

public enum DonationMethod {
    ONLINE("Online"),
    CHECK("Check"),
    CASH("Cash"),
    IN_KIND("In-kind");

    private final String label;

    DonationMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
