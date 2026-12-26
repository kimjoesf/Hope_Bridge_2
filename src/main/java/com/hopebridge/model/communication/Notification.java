package com.hopebridge.model.communication;

import com.hopebridge.model.core.CommunicationChannel;

import java.time.LocalDateTime;

public class Notification {
    private int id;
    private final int userId;
    private final CommunicationChannel channel;
    private final String subject;
    private final String body;
    private boolean read;
    private LocalDateTime createdAt;

    public Notification(int userId, CommunicationChannel channel, String subject, String body) {
        this(0, userId, channel, subject, body, false, null);
    }

    public Notification(int id, int userId, CommunicationChannel channel, String subject, String body,
                        boolean read, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.channel = channel;
        this.subject = subject;
        this.body = body;
        this.read = read;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getUserId() {
        return userId;
    }

    public CommunicationChannel getChannel() {
        return channel;
    }

    public String getSubject() {
        return subject;
    }

    public String getBody() {
        return body;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
