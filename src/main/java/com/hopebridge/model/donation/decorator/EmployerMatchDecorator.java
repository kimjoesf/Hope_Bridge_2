package com.hopebridge.model.donation.decorator;

import java.math.BigDecimal;

public class EmployerMatchDecorator extends ContributionDecorator {

    public EmployerMatchDecorator(Contribution contribution){
        super(contribution) ;
    }
    @Override
    public BigDecimal getAmount() {
        return super.getAmount().multiply(BigDecimal.valueOf(2)) ;
    }

    @Override
    public String getDescription() {
        return super.getDescription()+", Employer match";
    }
}
