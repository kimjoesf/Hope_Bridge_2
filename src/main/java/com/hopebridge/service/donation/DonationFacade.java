package com.hopebridge.service.donation;

import com.hopebridge.model.donation.Donation;
import com.hopebridge.model.donation.DonationMethod;
import com.hopebridge.model.donation.DonationStatus;
import com.hopebridge.model.donation.Payment;
import com.hopebridge.model.donation.PaymentProvider;
import com.hopebridge.model.donation.PaymentStatus;
import com.hopebridge.model.donation.decorator.Contribution;
import com.hopebridge.model.donation.decorator.CoverFeesDecorator;
import com.hopebridge.model.donation.decorator.DedicationDecorator;
import com.hopebridge.model.donation.decorator.EmployerMatchDecorator;
import com.hopebridge.model.donation.decorator.InKindContribution;
import com.hopebridge.model.donation.decorator.MoneyContribution;
import com.hopebridge.shared.NotificationSender;
import com.hopebridge.shared.ValidationUtil;

import java.util.ArrayList;
import java.util.List;

public class DonationFacade {
    private final DonationService donationService;
    private final PaymentService paymentService;
    private final NotificationSender notificationSender;

    public DonationFacade(DonationService donationService, PaymentService paymentService,
                          NotificationSender notificationSender) {
        ValidationUtil.requireNotNull(donationService, "Donation service");
        ValidationUtil.requireNotNull(paymentService, "Payment service");
        ValidationUtil.requireNotNull(notificationSender, "Notification sender");
        this.donationService = donationService;
        this.paymentService = paymentService;
        this.notificationSender = notificationSender;
    }

    public Donation submitDonation(Donation donation, boolean coverFees, boolean employerMatch,
                                   String dedication, PaymentProvider paymentProvider) {
        ValidationUtil.requireNotNull(donation, "Donation");
        ValidationUtil.requireNotNull(donation.getMethod(), "Donation method");
        ValidationUtil.requirePositive(donation.getBaseAmount(), "Base amount");

        Contribution contribution = buildContribution(donation, coverFees, employerMatch, dedication);

        donation.setFinalAmount(contribution.getAmount());
        donation.setDescription(contribution.getDescription());
        donation.setAddOns(buildAddOnsText(coverFees, employerMatch, dedication));
        donation.setTaxDeductibleAmount(contribution.getAmount());

        boolean online = donation.getMethod() == DonationMethod.ONLINE;
        if (online) {
            ValidationUtil.requireNotNull(paymentProvider, "Payment provider");
            donation.setStatus(DonationStatus.PENDING);
        } else {
            donation.setStatus(DonationStatus.COMPLETED);
        }

        int donationId = donationService.createDonation(donation);

        if (online) {
            Payment payment = paymentService.processPayment(donationId, donation.getFinalAmount(), paymentProvider);
            if (payment.getStatus() == PaymentStatus.COMPLETED) {
                donationService.updateStatus(donationId, DonationStatus.COMPLETED);
                donation.setStatus(DonationStatus.COMPLETED);
                notifyDonor(donation, "Donation received",
                        "Thank you! Your online donation was completed. Receipt number: " + donation.getReceiptNumber());
            } else {
                donationService.updateStatus(donationId, DonationStatus.FAILED);
                donation.setStatus(DonationStatus.FAILED);
                notifyDonor(donation, "Donation payment failed",
                        "Your payment could not be completed. Please try again. Reference: " + donation.getReference());
            }
        } else {
            notifyDonor(donation, "Donation received",
                    "Thank you! Your donation was recorded. Receipt number: " + donation.getReceiptNumber());
        }
        return donation;
    }

    public String buildReceiptText(Donation donation) {
        ValidationUtil.requireNotNull(donation, "Donation");
        StringBuilder receipt = new StringBuilder();
        receipt.append("   HOPEBRIDGE DONATION RECEIPT   \n");
        receipt.append("Receipt number: ").append(donation.getReceiptNumber()).append('\n');
        receipt.append("Reference: ").append(donation.getReference()).append('\n');
        receipt.append("Date: ").append(donation.getCreatedAt()).append('\n');
        receipt.append("Method: ").append(donation.getMethod().getLabel()).append('\n');
        receipt.append("------------------------------------------------\n");
        receipt.append(donation.getDescription()).append('\n');
        if (donation.getItemDescription() != null && !donation.getItemDescription().isBlank()) {
            receipt.append("Items: ").append(donation.getItemDescription()).append('\n');
        }
        if (donation.getCheckNumber() != null && !donation.getCheckNumber().isBlank()) {
            receipt.append("Check number: ").append(donation.getCheckNumber()).append('\n');
        }
        receipt.append("------------------------------------------------\n");
        receipt.append("Base amount: ").append(donation.getBaseAmount()).append('\n');
        receipt.append("Final amount: ").append(donation.getFinalAmount()).append('\n');
        receipt.append("Tax deductible amount: ").append(donation.getTaxDeductibleAmount()).append('\n');
        receipt.append("Status: ").append(donation.getStatus()).append('\n');
        receipt.append("Thank you for supporting HopeBridge.");
        return receipt.toString();
    }

    private Contribution buildContribution(Donation donation, boolean coverFees,
                                           boolean employerMatch, String dedication) {
        Contribution contribution;
        if (donation.getMethod() == DonationMethod.IN_KIND) {
            contribution = new InKindContribution(donation.getBaseAmount(), donation.getItemDescription());
        } else {
            contribution = new MoneyContribution(donation.getBaseAmount());
        }
        if (coverFees) {
            contribution = new CoverFeesDecorator(contribution);
        }
        if (employerMatch) {
            contribution = new EmployerMatchDecorator(contribution);
        }
        if (dedication != null && !dedication.isBlank()) {
            contribution = new DedicationDecorator(contribution, dedication.trim());
        }
        return contribution;
    }

    private String buildAddOnsText(boolean coverFees, boolean employerMatch, String dedication) {
        List<String> addOns = new ArrayList<>();
        if (coverFees) {
            addOns.add("COVER_FEES");
        }
        if (employerMatch) {
            addOns.add("EMPLOYER_MATCH");
        }
        if (dedication != null && !dedication.isBlank()) {
            addOns.add("DEDICATION");
        }
        return String.join(",", addOns);
    }

    private void notifyDonor(Donation donation, String subject, String body) {
        notificationSender.sendToUser(donation.getDonorId(), subject, body);
    }
}
