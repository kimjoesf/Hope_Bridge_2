package com.hopebridge.service.admin;

import com.hopebridge.app.Session;
import com.hopebridge.model.core.SystemModule;
import com.hopebridge.model.core.User;
import com.hopebridge.model.donation.Payment;
import com.hopebridge.model.donation.PaymentStatus;

import java.math.BigDecimal;
import java.util.List;

public class AdminAccessProxy implements AdminOperations {
    private final AdminOperations realService;
    private final Session session;

    public AdminAccessProxy(AdminOperations realService, Session session) {
        this.realService = realService;
        this.session = session;
    }

    private void checkAdmin() {
        if (!session.isAdmin()) {
            throw new IllegalStateException("Only an administrator can do this");
        }
    }

    @Override
    public int countUsers() {
        checkAdmin();
        return realService.countUsers();
    }

    @Override
    public int countDonations() {
        checkAdmin();
        return realService.countDonations();
    }

    @Override
    public BigDecimal sumCompletedDonations() {
        checkAdmin();
        return realService.sumCompletedDonations();
    }

    @Override
    public int countPayments() {
        checkAdmin();
        return realService.countPayments();
    }

    @Override
    public int countEvents() {
        checkAdmin();
        return realService.countEvents();
    }

    @Override
    public int countVolunteers() {
        checkAdmin();
        return realService.countVolunteers();
    }

    @Override
    public int countBeneficiaries() {
        checkAdmin();
        return realService.countBeneficiaries();
    }

    @Override
    public int countAidDistributions() {
        checkAdmin();
        return realService.countAidDistributions();
    }

    @Override
    public List<User> listUsers() {
        checkAdmin();
        return realService.listUsers();
    }

    @Override
    public void setUserActive(int userId, boolean active) {
        checkAdmin();
        if (!active && userId == session.getCurrentUserId()) {
            throw new IllegalArgumentException("You cannot deactivate your own account");
        }
        realService.setUserActive(userId, active);
    }

    @Override
    public List<Payment> listPayments() {
        checkAdmin();
        return realService.listPayments();
    }

    @Override
    public void updatePaymentStatus(int paymentId, PaymentStatus status) {
        checkAdmin();
        realService.updatePaymentStatus(paymentId, status);
    }

    @Override
    public boolean isModuleEnabled(SystemModule module) {
        checkAdmin();
        return realService.isModuleEnabled(module);
    }

    @Override
    public void setModuleEnabled(SystemModule module, boolean enabled) {
        checkAdmin();
        realService.setModuleEnabled(module, enabled);
    }
}
