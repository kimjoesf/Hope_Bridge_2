package com.hopebridge.model.donation.decorator;

import com.hopebridge.shared.ValidationUtil;

import java.math.BigDecimal;


public class MoneyContribution implements Contribution {
    private BigDecimal amount ;

    public MoneyContribution(BigDecimal amount){
        ValidationUtil.requirePositive(amount,"Donation amount");;
        this.amount = amount ;
    }

    @Override
    public BigDecimal getAmount() {
        return amount;
    }

    @Override
    public String getDescription() {
        return "Money Contribution of: "+ amount;
    }
}