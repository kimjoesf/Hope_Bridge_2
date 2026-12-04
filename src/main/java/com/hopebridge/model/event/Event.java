package com.hopebridge.model.event;

import com.hopebridge.model.event.state.EventState;

import java.time.LocalDateTime;

public class Event {
    private int id;
    private String title;
    private String description;
    private int categoryId;
    private String location;
    private LocalDateTime startsAt;
    private int capacity;
    private int registeredCount;
    private int createdBy;
    private EventLifecycleStatus lifecycleStatus = EventLifecycleStatus.DRAFT;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private transient EventState state;

    public void publish() {
        requireState().publish(this);
    }

    public void cancel() {
        requireState().cancel(this);
    }

    public void complete() {
        requireState().complete(this);
    }

    public boolean canEdit() {
        return state != null && state.canEdit();
    }

    public boolean canRegister() {
        return state != null && state.canRegister() && !isFull();
    }

    public boolean isFull() {
        return registeredCount >= capacity;
    }

    public int getSeatsLeft() {
        return Math.max(0, capacity - registeredCount);
    }

    public boolean isPast() {
        return startsAt != null && startsAt.isBefore(LocalDateTime.now());
    }

    private EventState requireState() {
        if (state == null) {
            throw new IllegalStateException("Event state has not been initialized");
        }
        return state;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public void setStartsAt(LocalDateTime startsAt) {
        this.startsAt = startsAt;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public int getRegisteredCount() {
        return registeredCount;
    }

    public void setRegisteredCount(int registeredCount) {
        this.registeredCount = registeredCount;
    }

    public int getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(int createdBy) {
        this.createdBy = createdBy;
    }

    public EventLifecycleStatus getLifecycleStatus() {
        return lifecycleStatus;
    }

    public void setLifecycleStatus(EventLifecycleStatus lifecycleStatus) {
        this.lifecycleStatus = lifecycleStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public EventState getState() {
        return state;
    }

    public void setState(EventState state) {
        this.state = state;
        if (state != null) {
            this.lifecycleStatus = state.getStatus();
        }
    }
}
