package com.hopebridge.controller.donation;

import com.hopebridge.app.Session;
import com.hopebridge.model.core.LookupType;
import com.hopebridge.model.donation.Donation;
import com.hopebridge.model.donation.DonationMethod;
import com.hopebridge.model.donation.PaymentProvider;
import com.hopebridge.service.donation.DonationFacade;
import com.hopebridge.service.donation.DonationService;
import com.hopebridge.shared.LookupCatalog; 
import com.hopebridge.view.donation.DonationModulePanel;

import javax.swing.JOptionPane;
import java.math.BigDecimal;
import java.util.List;

public class DonationController {
    private final DonationModulePanel view;
    private final DonationFacade facade;
    private final DonationService donationService;
    private final LookupCatalog lookupCatalog;
    private final Session session;

    public DonationController(DonationModulePanel view, DonationFacade facade,
                              DonationService donationService, LookupCatalog lookupCatalog, Session session) {
        this.view = view;
        this.facade = facade;
        this.donationService = donationService;
        this.lookupCatalog = lookupCatalog;
        this.session = session;
        wireListeners();
        loadCategories();
    }

    private void wireListeners() {
        view.addDonateListener(event -> handleDonate());
        view.addRefreshListener(event -> refreshHistory());
        view.addMethodChangeListener(event -> view.updateMethodFieldsVisibility());
    }

    private void loadCategories() {
        view.setCategories(lookupCatalog.getActiveItems(LookupType.DONATION_CATEGORY));
    }

    public void refreshHistory() {
        List<Donation> donations = donationService.listByDonor(session.getCurrentUserId());
        view.showHistory(donations);
    }

    private void handleDonate() {
        try {
            Donation donation = buildDonationFromForm();
            Donation saved = facade.submitDonation(
                    donation,
                    view.isCoverFeesSelected(),
                    view.isEmployerMatchSelected(),
                    view.getDedication(),
                    donation.getMethod() == DonationMethod.ONLINE ? view.getSelectedProvider() : null
            );
            view.showReceipt(facade.buildReceiptText(saved));
            view.clearForm();
            refreshHistory();
            JOptionPane.showMessageDialog(view,
                    "Donation recorded. Receipt number: " + saved.getReceiptNumber(),
                    "Donation successful", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(view, ex.getMessage(), "Invalid input", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(view, "Could not save the donation. Please try again.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Donation buildDonationFromForm() {
        String amountText = view.getAmountText().trim();
        if (amountText.isEmpty()) {
            throw new IllegalArgumentException("Amount is required");
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(amountText);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Amount must be a valid number");
        }

        Donation donation = new Donation();
        donation.setDonorId(session.getCurrentUserId());
        donation.setCategoryId(view.getSelectedCategoryId());
        donation.setMethod(view.getSelectedMethod());
        donation.setBaseAmount(amount);

        if (donation.getMethod() == DonationMethod.IN_KIND) {
            String items = view.getItemDescription().trim();
            if (items.isEmpty()) {
                throw new IllegalArgumentException("Item description is required for in-kind donations");
            }
            donation.setItemDescription(items);
        }
        if (donation.getMethod() == DonationMethod.CHECK) {
            String checkNumber = view.getCheckNumber().trim();
            if (checkNumber.isEmpty()) {
                throw new IllegalArgumentException("Check number is required for check donations");
            }
            donation.setCheckNumber(checkNumber);
        }
        return donation;
    }
}
