package com.hopebridge.model.donation.decorator;

import java.math.BigDecimal;

public class CoverFeesDecorator extends ContributionDecorator {

    private final BigDecimal FEE_AMOUNT =  BigDecimal.valueOf(7);
    public CoverFeesDecorator(Contribution contribution){
        super(contribution) ;
    }

    @Override
    public BigDecimal getAmount() {
        return super.getAmount().add(FEE_AMOUNT);
    }

    @Override
    public String getDescription() {
        return super.getDescription()+", processing fees covered";
    }
}