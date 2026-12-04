package com.hopebridge.model.core;

import java.time.LocalDateTime;
import java.util.List;

public abstract class User {
    private int id;
    private String fullName;
    private String email;
    private String passwordHash;
    private String phone;
    private CommunicationChannel preferredChannel = CommunicationChannel.EMAIL;
    private boolean active = true;
    private LocalDateTime createdAt;

    public abstract Role getRole();

    public abstract List<SystemModule> getVisibleModules();

    public String getControlPanelTitle() {
        return getRole().getLabel() + " Control Panel";
    }

    public boolean hasModule(SystemModule module) {
        return getVisibleModules().contains(module);
    }

    public boolean isAdmin() {
        return getRole() == Role.ADMIN;
    }

    public boolean isDonor() {
        return getRole() == Role.DONOR;
    }

    public boolean isVolunteer() {
        return getRole() == Role.VOLUNTEER;
    }

    public boolean isBeneficiary() {
        return getRole() == Role.BENEFICIARY;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public CommunicationChannel getPreferredChannel() {
        return preferredChannel;
    }

    public void setPreferredChannel(CommunicationChannel preferredChannel) {
        this.preferredChannel = preferredChannel;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
