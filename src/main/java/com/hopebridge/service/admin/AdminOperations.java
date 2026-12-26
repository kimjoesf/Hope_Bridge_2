package com.hopebridge.service.admin;

import com.hopebridge.model.core.SystemModule;
import com.hopebridge.model.core.User;
import com.hopebridge.model.donation.Payment;
import com.hopebridge.model.donation.PaymentStatus;

import java.math.BigDecimal;
import java.util.List;

public interface AdminOperations {
    int countUsers();

    int countDonations();

    BigDecimal sumCompletedDonations();

    int countPayments();

    int countEvents();

    int countVolunteers();

    int countBeneficiaries();

    int countAidDistributions();

    List<User> listUsers();

    void setUserActive(int userId, boolean active);

    List<Payment> listPayments();

    void updatePaymentStatus(int paymentId, PaymentStatus status);

    boolean isModuleEnabled(SystemModule module);

    void setModuleEnabled(SystemModule module, boolean enabled);
}
