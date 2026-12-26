package com.hopebridge.model.communication.strategy;

import com.hopebridge.model.communication.Notification;
import com.hopebridge.model.core.CommunicationChannel;
import com.hopebridge.model.core.User;

public class EmailStrategy implements CommunicationStrategy {

    @Override
    public CommunicationChannel getChannel() {
        return CommunicationChannel.EMAIL;
    }

    @Override
    public Notification deliver(User recipient, String subject, String body) {
        String text = "To: " + recipient.getEmail() + "\n"
                + "Subject: " + subject + "\n\n"
                + "Dear " + recipient.getFullName() + ",\n\n"
                + body + "\n\n"
                + "Kind regards,\n"
                + "The HopeBridge Team";
        return new Notification(recipient.getId(), getChannel(), subject, text);
    }
}
