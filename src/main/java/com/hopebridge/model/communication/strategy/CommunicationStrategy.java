package com.hopebridge.model.communication.strategy;

import com.hopebridge.model.communication.Notification;
import com.hopebridge.model.core.CommunicationChannel;
import com.hopebridge.model.core.User;

public interface CommunicationStrategy {
    CommunicationChannel getChannel();

    Notification deliver(User recipient, String subject, String body);
}
