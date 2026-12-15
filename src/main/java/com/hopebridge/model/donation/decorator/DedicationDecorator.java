package com.hopebridge.model.donation.decorator;

import java.math.BigDecimal;

public class DedicationDecorator extends ContributionDecorator{
    private String dedication ;
    public DedicationDecorator(Contribution contribution, String dedication){
        super(contribution);
        this.dedication = dedication;
    }
    @Override
    public BigDecimal getAmount() {
        return super.getAmount();
    }

    @Override
    public String getDescription() {
        return super.getDescription()+" in honor of "+dedication;
    }
}
