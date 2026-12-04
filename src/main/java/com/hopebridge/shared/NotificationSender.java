package com.hopebridge.shared;

import com.hopebridge.model.core.Role;

import java.util.List;

public interface NotificationSender {
    void sendToUser(int userId, String subject, String body);

    void sendToUsers(List<Integer> userIds, String subject, String body);

    void sendToRole(Role role, String subject, String body);

    void sendToAllUsers(String subject, String body);
}
