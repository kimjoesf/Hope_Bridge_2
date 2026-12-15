package com.hopebridge.model.donation.adapter;

import java.math.BigDecimal;

public class PayPalAdapter implements PaymentGateway {
 PayPalAdaptee adaptee ;
    public PayPalAdapter(PayPalAdaptee adaptee){
        this.adaptee = adaptee ;
    }

    @Override
    public String processPayment(BigDecimal amount) {
        boolean result = adaptee.makePayment(amount.doubleValue(),"USD");
        String message = result ? adaptee.getLastTransactionId(): "payment failed" ;
        return message ;
    }
}