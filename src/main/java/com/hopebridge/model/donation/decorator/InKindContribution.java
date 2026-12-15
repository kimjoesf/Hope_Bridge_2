package com.hopebridge.model.donation.decorator;

import com.hopebridge.shared.ValidationUtil;

import java.math.BigDecimal;

public class InKindContribution implements Contribution {
    private BigDecimal estimatedValue ;
    private String itemDescription ;

    public InKindContribution(BigDecimal amount, String itemDescription ){
        ValidationUtil.requirePositive(amount, "Estimated value");
        this.estimatedValue = amount ;
        this.itemDescription = ValidationUtil.requireNotBlank(itemDescription, "Item description"); ;
    }
    @Override
    public BigDecimal getAmount() {
        return estimatedValue;
    }

    @Override
    public String getDescription() {
        return "In Kind Contribution donation, items: "+itemDescription+" estimated amount ("+estimatedValue+")";
    }
}
