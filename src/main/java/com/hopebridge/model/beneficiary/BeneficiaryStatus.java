package com.hopebridge.model.beneficiary;

/** Persisted assistance status of a beneficiary profile (stored as the uppercase name). */
public enum BeneficiaryStatus {
    NEW("New"),
    ASSESSED("Assessed"),
    RECEIVING_AID("Receiving aid"),
    CLOSED("Closed");

    private final String label;

    BeneficiaryStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
