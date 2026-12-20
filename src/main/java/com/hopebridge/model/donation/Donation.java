package com.hopebridge.model.donation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Donation {
    private int id;
    private int donorId;
    private int categoryId;
    private DonationMethod method;
    private BigDecimal baseAmount;
    private BigDecimal finalAmount;
    private BigDecimal taxDeductibleAmount;
    private String description;
    private String addOns;
    private String itemDescription;
    private String checkNumber;
    private DonationStatus status = DonationStatus.PENDING;
    // to be changed for a single transaction reference
    private String reference;
    private String receiptNumber;
    // to be changed for a single transaction reference
    private LocalDateTime createdAt;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getDonorId() {
        return donorId;
    }

    public void setDonorId(int donorId) {
        this.donorId = donorId;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public DonationMethod getMethod() {
        return method;
    }

    public void setMethod(DonationMethod method) {
        this.method = method;
    }

    public BigDecimal getBaseAmount() {
        return baseAmount;
    }

    public void setBaseAmount(BigDecimal baseAmount) {
        this.baseAmount = baseAmount;
    }

    public BigDecimal getFinalAmount() {
        return finalAmount;
    }

    public void setFinalAmount(BigDecimal finalAmount) {
        this.finalAmount = finalAmount;
    }

    public BigDecimal getTaxDeductibleAmount() {
        return taxDeductibleAmount;
    }

    public void setTaxDeductibleAmount(BigDecimal taxDeductibleAmount) {
        this.taxDeductibleAmount = taxDeductibleAmount;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAddOns() {
        return addOns;
    }

    public void setAddOns(String addOns) {
        this.addOns = addOns;
    }

    public String getItemDescription() {
        return itemDescription;
    }

    public void setItemDescription(String itemDescription) {
        this.itemDescription = itemDescription;
    }

    public String getCheckNumber() {
        return checkNumber;
    }

    public void setCheckNumber(String checkNumber) {
        this.checkNumber = checkNumber;
    }

    public DonationStatus getStatus() {
        return status;
    }

    public void setStatus(DonationStatus status) {
        this.status = status;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public String getReceiptNumber() {
        return receiptNumber;
    }

    public void setReceiptNumber(String receiptNumber) {
        this.receiptNumber = receiptNumber;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
