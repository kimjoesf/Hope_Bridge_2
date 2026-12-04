package com.hopebridge.shared;

import com.hopebridge.model.donation.Payment;
import com.hopebridge.model.donation.PaymentStatus;

import java.util.List;

public interface PaymentAdministration {
    List<Payment> listPayments();

    int countPayments();

    void updatePaymentStatus(int paymentId, PaymentStatus status);
}
