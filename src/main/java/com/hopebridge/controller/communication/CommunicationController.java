package com.hopebridge.controller.communication;

import com.hopebridge.app.Session;
import com.hopebridge.model.communication.Notification;
import com.hopebridge.model.core.Role;
import com.hopebridge.model.core.User;
import com.hopebridge.service.communication.CommunicationService;
import com.hopebridge.view.communication.CommunicationModulePanel;

import java.util.ArrayList;
import java.util.List;

public class CommunicationController {
    private final CommunicationModulePanel view;
    private final CommunicationService communicationService;
    private final User currentUser;
    private List<Notification> inbox = new ArrayList<>();

    public CommunicationController(CommunicationModulePanel view, CommunicationService communicationService,
                                   Session session) {
        this.view = view;
        this.communicationService = communicationService;
        this.currentUser = session.getCurrentUser()
                .orElseThrow(() -> new IllegalStateException("A user must be logged in to open the inbox"));

        view.setBroadcastVisible(currentUser.isAdmin());
        view.addRefreshListener(event -> loadInbox());
        view.addMarkAllReadListener(event -> markAllAsRead());
        view.addRowSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                openSelected();
            }
        });
        view.addSendBroadcastListener(event -> sendBroadcast());
        loadInbox();
    }

    private void loadInbox() {
        try {
            inbox = communicationService.listInbox(currentUser.getId());
            view.showInbox(inbox);
            refreshUnreadCount();
        } catch (RuntimeException ex) {
            view.showError("Could not load your messages.");
        }
    }

    private void openSelected() {
        int id = view.getSelectedNotificationId();
        if (id == 0) {
            view.clearMessage();
            return;
        }
        for (Notification notification : inbox) {
            if (notification.getId() == id) {
                view.showMessage(notification);
                if (!notification.isRead()) {
                    markAsRead(notification);
                }
                return;
            }
        }
    }

    private void markAsRead(Notification notification) {
        try {
            communicationService.markAsRead(notification.getId(), currentUser.getId());
            notification.setRead(true);
            view.markSelectedAsRead();
            refreshUnreadCount();
        } catch (RuntimeException ex) {
            view.showError("Could not update the message.");
        }
    }

    private void markAllAsRead() {
        try {
            communicationService.markAllAsRead(currentUser.getId());
            loadInbox();
        } catch (RuntimeException ex) {
            view.showError("Could not update your messages.");
        }
    }

    private void sendBroadcast() {
        if (!currentUser.isAdmin()) {
            view.showWarning("Only an administrator can send announcements.");
            return;
        }
        try {
            Role role = view.getBroadcastRole();
            int sent = communicationService.broadcast(role, view.getBroadcastSubject(), view.getBroadcastBody());
            String recipients = view.getBroadcastRecipientLabel().toLowerCase();
            view.clearBroadcast();
            loadInbox();
            view.showInfo("Announcement sent to " + sent + (sent == 1 ? " user" : " users") + " (" + recipients + ").");
        } catch (IllegalArgumentException ex) {
            view.showWarning(ex.getMessage());
        } catch (RuntimeException ex) {
            view.showError("Could not send the announcement.");
        }
    }

    private void refreshUnreadCount() {
        view.setUnreadCount(communicationService.countUnread(currentUser.getId()));
    }
}
