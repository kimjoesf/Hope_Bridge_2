package com.hopebridge.controller.core;

import com.hopebridge.app.Session;
import com.hopebridge.model.core.User;
import com.hopebridge.service.core.AuthService;
import com.hopebridge.view.core.ProfilePanel;

import javax.swing.JOptionPane;

/** Lets the logged-in user edit their own profile and password. */
public class ProfileController {
    private final ProfilePanel view;
    private final AuthService authService;
    private final Session session;

    public ProfileController(ProfilePanel view, AuthService authService, Session session) {
        this.view = view;
        this.authService = authService;
        this.session = session;
        view.addSaveListener(event -> handleSave());
        view.addChangePasswordListener(event -> handleChangePassword());
        session.getCurrentUser().ifPresent(view::setUser);
    }

    private void handleSave() {
        try {
            User updated = authService.updateProfile(session.getCurrentUserId(),
                    view.getFullName(), view.getPhone(), view.getSelectedChannel());
            session.login(updated); // keep the session's User object in step with the database
            view.setUser(updated);
            JOptionPane.showMessageDialog(view, "Profile saved.", "Profile", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(view, ex.getMessage(), "Invalid input", JOptionPane.WARNING_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(view, "Could not save the profile. Please try again.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleChangePassword() {
        String current = view.getCurrentPassword();
        String newPassword = view.getNewPassword();
        String confirm = view.getConfirmPassword();
        if (!newPassword.equals(confirm)) {
            JOptionPane.showMessageDialog(view, "New passwords do not match", "Invalid input",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            int userId = session.getCurrentUserId();
            authService.changePassword(userId, current, newPassword);
            authService.findById(userId).ifPresent(session::login);
            JOptionPane.showMessageDialog(view, "Password changed.", "Profile", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(view, ex.getMessage(), "Invalid input", JOptionPane.WARNING_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(view, "Could not change the password. Please try again.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
