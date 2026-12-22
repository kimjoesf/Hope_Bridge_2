package com.hopebridge.model.volunteer;

import java.time.LocalDateTime;

public class VolunteerAssignment {
    private int id;
    private int eventId;
    private int volunteerId;
    private String task;
    private VolunteerAssignmentStatus status = VolunteerAssignmentStatus.ASSIGNED;
    private LocalDateTime assignedAt;

    public VolunteerAssignment() {
    }

    public VolunteerAssignment(int id, int eventId, int volunteerId, String task,
                               VolunteerAssignmentStatus status, LocalDateTime assignedAt) {
        this.id = id;
        this.eventId = eventId;
        this.volunteerId = volunteerId;
        this.task = task;
        this.status = status;
        this.assignedAt = assignedAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getEventId() {
        return eventId;
    }

    public void setEventId(int eventId) {
        this.eventId = eventId;
    }

    public int getVolunteerId() {
        return volunteerId;
    }

    public void setVolunteerId(int volunteerId) {
        this.volunteerId = volunteerId;
    }

    public String getTask() {
        return task;
    }

    public void setTask(String task) {
        this.task = task;
    }

    public VolunteerAssignmentStatus getStatus() {
        return status;
    }

    public void setStatus(VolunteerAssignmentStatus status) {
        this.status = status;
    }

    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }

    public void setAssignedAt(LocalDateTime assignedAt) {
        this.assignedAt = assignedAt;
    }
}
