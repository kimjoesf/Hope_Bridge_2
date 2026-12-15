package com.hopebridge.model.donation.adapter;

import java.math.BigDecimal;

public class StripeAdapter implements PaymentGateway {
  StripeAdaptee adaptee ;
    public StripeAdapter(StripeAdaptee adaptee){
        this.adaptee = adaptee ;
    }

    @Override
    public String processPayment(BigDecimal amount) {
        return adaptee.charge(amount.intValue());
    }
}