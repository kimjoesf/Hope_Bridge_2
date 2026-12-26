package com.hopebridge.model.communication.strategy;

import com.hopebridge.model.communication.Notification;
import com.hopebridge.model.core.CommunicationChannel;
import com.hopebridge.model.core.User;

public class SmsStrategy implements CommunicationStrategy {
    public static final int SMS_LIMIT = 160;

    @Override
    public CommunicationChannel getChannel() {
        return CommunicationChannel.SMS;
    }

    @Override
    public Notification deliver(User recipient, String subject, String body) {
        String text = "HopeBridge: " + subject + " - " + body.replaceAll("\\s+", " ");
        if (text.length() > SMS_LIMIT) {
            text = text.substring(0, SMS_LIMIT - 3) + "...";
        }
        return new Notification(recipient.getId(), getChannel(), subject, text);
    }
}
