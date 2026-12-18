package com.hopebridge.app;

import com.hopebridge.model.core.Role;
import com.hopebridge.shared.NotificationSender;

import java.util.List;

// Temporary stand-in until Member 6's CommunicationService is merged. Delete then.
public class ConsoleNotificationSender implements NotificationSender {

    @Override
    public void sendToUser(int userId, String subject, String body) {
        System.out.println("[NOTIFY -> user " + userId + "] " + subject + ": " + body);
    }

    @Override
    public void sendToUsers(List<Integer> userIds, String subject, String body) {
        for (Integer userId : userIds) {
            sendToUser(userId, subject, body);
        }
    }

    @Override
    public void sendToRole(Role role, String subject, String body) {
        System.out.println("[NOTIFY -> role " + role + "] " + subject + ": " + body);
    }

    @Override
    public void sendToAllUsers(String subject, String body) {
        System.out.println("[NOTIFY -> all users] " + subject + ": " + body);
    }
}
