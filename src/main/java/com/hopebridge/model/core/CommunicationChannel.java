package com.hopebridge.model.core;

public enum CommunicationChannel {
    EMAIL("Email"),
    SMS("SMS"),
    SOCIAL("Social Media");

    private final String label;

    CommunicationChannel(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
