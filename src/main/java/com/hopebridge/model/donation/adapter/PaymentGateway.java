package com.hopebridge.model.donation.adapter;

import java.math.BigDecimal;

public interface PaymentGateway {
    String processPayment(BigDecimal amount) ;
}