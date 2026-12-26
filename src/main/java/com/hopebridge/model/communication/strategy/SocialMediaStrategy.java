package com.hopebridge.model.communication.strategy;

import com.hopebridge.model.communication.Notification;
import com.hopebridge.model.core.CommunicationChannel;
import com.hopebridge.model.core.User;

import java.util.Locale;

public class SocialMediaStrategy implements CommunicationStrategy {
    public static final int POST_LIMIT = 280;
    private static final String HASHTAG = " #HopeBridge";

    @Override
    public CommunicationChannel getChannel() {
        return CommunicationChannel.SOCIAL;
    }

    @Override
    public Notification deliver(User recipient, String subject, String body) {
        String mention = "@" + handleOf(recipient) + " ";
        String message = subject + ": " + body.replaceAll("\\s+", " ");
        int room = POST_LIMIT - mention.length() - HASHTAG.length();
        if (message.length() > room) {
            message = message.substring(0, room - 3) + "...";
        }
        return new Notification(recipient.getId(), getChannel(), subject, mention + message + HASHTAG);
    }

    private static String handleOf(User recipient) {
        String handle = recipient.getFullName() == null ? ""
                : recipient.getFullName().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return handle.isEmpty() ? "user" + recipient.getId() : handle;
    }
}
