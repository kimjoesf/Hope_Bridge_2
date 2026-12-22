package com.hopebridge.app;

import com.hopebridge.model.core.User;

import java.util.Optional;

public class Session {
    private User currentUser;

    public void login(User user) {
        if (user == null) {
            throw new IllegalArgumentException("user must not be null");
        }
        this.currentUser = user;
    }

    public void logout() {
        currentUser = null;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public boolean isAdmin() {
        return currentUser != null && currentUser.isAdmin();
    }

    public Optional<User> getCurrentUser() {
        return Optional.ofNullable(currentUser);
    }

    public int getCurrentUserId() {
        if (currentUser == null) {
            throw new IllegalStateException("No user is logged in");
        }
        return currentUser.getId();
    }
}
