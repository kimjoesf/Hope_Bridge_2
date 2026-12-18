package com.hopebridge.controller.core;

import com.hopebridge.app.Session;
import com.hopebridge.model.core.User;
import com.hopebridge.service.core.AuthService;
import com.hopebridge.view.core.LoginPanel;
import com.hopebridge.view.core.RegisterPanel;

import javax.swing.JOptionPane;
import java.util.function.Consumer;

/** Handles the login and registration screens. */
public class AuthController {
    private final LoginPanel loginPanel;
    private final RegisterPanel registerPanel;
    private final AuthService authService;
    private final Session session;
    private final Consumer<User> onLoginSuccess;
    private final Runnable onShowRegister;
    private final Runnable onShowLogin;

    public AuthController(LoginPanel loginPanel, RegisterPanel registerPanel, AuthService authService, Session session,
                          Consumer<User> onLoginSuccess, Runnable onShowRegister, Runnable onShowLogin) {
        this.loginPanel = loginPanel;
        this.registerPanel = registerPanel;
        this.authService = authService;
        this.session = session;
        this.onLoginSuccess = onLoginSuccess;
        this.onShowRegister = onShowRegister;
        this.onShowLogin = onShowLogin;

        loginPanel.addLoginListener(event -> handleLogin());
        loginPanel.addGoToRegisterListener(event -> {
            loginPanel.showError(null);
            registerPanel.clear();
            onShowRegister.run();
        });
        registerPanel.addRegisterListener(event -> handleRegister());
        registerPanel.addBackListener(event -> {
            registerPanel.clear();
            onShowLogin.run();
        });
    }

    private void handleLogin() {
        String email = loginPanel.getEmail();
        String password = loginPanel.getPassword();
        try {
            User user = authService.login(email, password);
            session.login(user);
            loginPanel.clear();
            onLoginSuccess.accept(user);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            loginPanel.showError(ex.getMessage());
            loginPanel.focusPassword();
        } catch (RuntimeException ex) {
            loginPanel.showError("Login failed. Please try again.");
        }
    }

    private void handleRegister() {
        String password = registerPanel.getPassword();
        String confirm = registerPanel.getConfirmPassword();
        if (!password.equals(confirm)) {
            registerPanel.showError("Passwords do not match");
            return;
        }
        try {
            User user = authService.register(registerPanel.getFullName(), registerPanel.getEmail(), password,
                    registerPanel.getPhone(), registerPanel.getSelectedRole(), registerPanel.getSelectedChannel());
            JOptionPane.showMessageDialog(registerPanel, "Account created, please log in.",
                    "Registration complete", JOptionPane.INFORMATION_MESSAGE);
            registerPanel.clear();
            loginPanel.clear();
            loginPanel.setEmail(user.getEmail());
            onShowLogin.run();
            loginPanel.focusPassword();
        } catch (IllegalArgumentException ex) {
            registerPanel.showError(ex.getMessage());
        } catch (RuntimeException ex) {
            registerPanel.showError("Could not create the account. Please try again.");
        }
    }
}
