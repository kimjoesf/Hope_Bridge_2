package com.hopebridge.model.beneficiary;

/** One row of beneficiary_profiles: the assessed need and assistance status of a BENEFICIARY user. */
public class BeneficiaryProfile {
    private int userId;
    private int needId;
    private BeneficiaryStatus status = BeneficiaryStatus.NEW;
    private String notes;

    public BeneficiaryProfile() {
    }

    public BeneficiaryProfile(int userId, int needId, BeneficiaryStatus status, String notes) {
        this.userId = userId;
        this.needId = needId;
        this.status = status;
        this.notes = notes;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getNeedId() {
        return needId;
    }

    public void setNeedId(int needId) {
        this.needId = needId;
    }

    public BeneficiaryStatus getStatus() {
        return status;
    }

    public void setStatus(BeneficiaryStatus status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
