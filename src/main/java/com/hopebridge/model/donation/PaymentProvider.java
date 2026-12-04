package com.hopebridge.model.donation;

public enum PaymentProvider {
    PAYPAL("PayPal"),
    STRIPE("Stripe");

    private final String label;

    PaymentProvider(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
