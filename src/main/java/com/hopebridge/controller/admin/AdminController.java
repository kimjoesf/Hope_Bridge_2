package com.hopebridge.controller.admin;

import com.hopebridge.model.core.SystemModule;
import com.hopebridge.service.admin.AdminOperations;
import com.hopebridge.view.admin.AdminModulePanel;

import java.util.EnumMap;
import java.util.Map;

public class AdminController {
    private final AdminModulePanel view;
    private final AdminOperations admin;
    private final Runnable onModulesChanged;

    public AdminController(AdminModulePanel view, AdminOperations admin, Runnable onModulesChanged) {
        this.view = view;
        this.admin = admin;
        this.onModulesChanged = onModulesChanged;

        view.addRefreshDashboardListener(event -> loadDashboard());
        view.addRefreshUsersListener(event -> loadUsers());
        view.addActivateListener(event -> changeUserStatus(true));
        view.addDeactivateListener(event -> changeUserStatus(false));
        view.addRefreshPaymentsListener(event -> loadPayments());
        view.addUpdateStatusListener(event -> updatePaymentStatus());
        view.addSaveModulesListener(event -> saveModules());

        loadDashboard();
        loadUsers();
        loadPayments();
        loadModules();
    }

    private void loadDashboard() {
        try {
            view.showDashboard(admin.countUsers(), admin.countDonations(), admin.sumCompletedDonations(),
                    admin.countPayments(), admin.countEvents(), admin.countVolunteers(),
                    admin.countBeneficiaries(), admin.countAidDistributions());
        } catch (RuntimeException ex) {
            view.showError(ex.getMessage());
        }
    }

    private void loadUsers() {
        try {
            view.showUsers(admin.listUsers());
        } catch (RuntimeException ex) {
            view.showError(ex.getMessage());
        }
    }

    private void loadPayments() {
        try {
            view.showPayments(admin.listPayments());
        } catch (RuntimeException ex) {
            view.showError(ex.getMessage());
        }
    }

    private void loadModules() {
        try {
            Map<SystemModule, Boolean> enabled = new EnumMap<>(SystemModule.class);
            for (SystemModule module : SystemModule.values()) {
                enabled.put(module, admin.isModuleEnabled(module));
            }
            view.showModules(enabled);
        } catch (RuntimeException ex) {
            view.showError(ex.getMessage());
        }
    }

    private void changeUserStatus(boolean active) {
        int userId = view.getSelectedUserId();
        if (userId == 0) {
            view.showWarning("Select a user first.");
            return;
        }
        try {
            admin.setUserActive(userId, active);
            loadUsers();
            view.showInfo(active ? "The account is active." : "The account is deactivated.");
        } catch (IllegalArgumentException ex) {
            view.showWarning(ex.getMessage());
        } catch (RuntimeException ex) {
            view.showError(ex.getMessage());
        }
    }

    private void updatePaymentStatus() {
        int paymentId = view.getSelectedPaymentId();
        if (paymentId == 0) {
            view.showWarning("Select a payment first.");
            return;
        }
        try {
            admin.updatePaymentStatus(paymentId, view.getSelectedStatus());
            loadPayments();
        } catch (IllegalArgumentException ex) {
            view.showWarning(ex.getMessage());
        } catch (RuntimeException ex) {
            view.showError(ex.getMessage());
        }
    }

    private void saveModules() {
        try {
            for (Map.Entry<SystemModule, Boolean> entry : view.getModules().entrySet()) {
                admin.setModuleEnabled(entry.getKey(), entry.getValue());
            }
            view.showInfo("Module settings saved.");
            onModulesChanged.run();
        } catch (RuntimeException ex) {
            view.showError(ex.getMessage());
        }
    }
}
