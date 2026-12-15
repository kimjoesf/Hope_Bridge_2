package com.hopebridge.model.donation.decorator;

import java.math.BigDecimal;

public abstract class ContributionDecorator implements Contribution {

    Contribution contribution ;
    public ContributionDecorator(Contribution contribution){
        this.contribution = contribution ;
    }

    @Override
    public BigDecimal getAmount() {
        return contribution.getAmount();
    }

    @Override
    public String getDescription() {
        return contribution.getDescription();
    }
}
