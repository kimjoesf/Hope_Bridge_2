package com.hopebridge.service.admin;

import com.hopebridge.model.core.SystemModule;
import com.hopebridge.model.core.User;
import com.hopebridge.model.donation.Payment;
import com.hopebridge.model.donation.PaymentStatus;
import com.hopebridge.shared.BeneficiaryQueries;
import com.hopebridge.shared.DonationQueries;
import com.hopebridge.shared.EventCatalog;
import com.hopebridge.shared.ModuleSettings;
import com.hopebridge.shared.NotificationSender;
import com.hopebridge.shared.PaymentAdministration;
import com.hopebridge.shared.UserGateway;
import com.hopebridge.shared.VolunteerEventQueries;

import java.math.BigDecimal;
import java.util.List;

public class AdminService implements AdminOperations {
    private final UserGateway userGateway;
    private final ModuleSettings moduleSettings;
    private final DonationQueries donationQueries;
    private final PaymentAdministration paymentAdministration;
    private final EventCatalog eventCatalog;
    private final VolunteerEventQueries volunteerQueries;
    private final BeneficiaryQueries beneficiaryQueries;
    private final NotificationSender notificationSender;

    public AdminService(UserGateway userGateway, ModuleSettings moduleSettings, DonationQueries donationQueries,
                        PaymentAdministration paymentAdministration, EventCatalog eventCatalog,
                        VolunteerEventQueries volunteerQueries, BeneficiaryQueries beneficiaryQueries,
                        NotificationSender notificationSender) {
        this.userGateway = userGateway;
        this.moduleSettings = moduleSettings;
        this.donationQueries = donationQueries;
        this.paymentAdministration = paymentAdministration;
        this.eventCatalog = eventCatalog;
        this.volunteerQueries = volunteerQueries;
        this.beneficiaryQueries = beneficiaryQueries;
        this.notificationSender = notificationSender;
    }

    @Override
    public int countUsers() {
        return userGateway.countUsers();
    }

    @Override
    public int countDonations() {
        return donationQueries.countDonations();
    }

    @Override
    public BigDecimal sumCompletedDonations() {
        return donationQueries.sumCompletedDonations();
    }

    @Override
    public int countPayments() {
        return paymentAdministration.countPayments();
    }

    @Override
    public int countEvents() {
        return eventCatalog.countEvents();
    }

    @Override
    public int countVolunteers() {
        return volunteerQueries.countVolunteers();
    }

    @Override
    public int countBeneficiaries() {
        return beneficiaryQueries.countBeneficiaries();
    }

    @Override
    public int countAidDistributions() {
        return beneficiaryQueries.countAidDistributions();
    }

    @Override
    public List<User> listUsers() {
        return userGateway.listAllUsers();
    }

    @Override
    public void setUserActive(int userId, boolean active) {
        userGateway.setUserActive(userId, active);
        if (active) {
            notificationSender.sendToUser(userId, "Account reactivated",
                    "Your HopeBridge account is active again. You can log in as usual.");
        }
    }

    @Override
    public List<Payment> listPayments() {
        return paymentAdministration.listPayments();
    }

    @Override
    public void updatePaymentStatus(int paymentId, PaymentStatus status) {
        paymentAdministration.updatePaymentStatus(paymentId, status);
    }

    @Override
    public boolean isModuleEnabled(SystemModule module) {
        return moduleSettings.isEnabled(module);
    }

    @Override
    public void setModuleEnabled(SystemModule module, boolean enabled) {
        moduleSettings.setEnabled(module, enabled);
    }
}
