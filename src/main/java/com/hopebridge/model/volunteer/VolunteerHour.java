package com.hopebridge.model.volunteer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class VolunteerHour {
    private int id;
    private int volunteerId;
    private Integer eventId;
    private LocalDate workDate;
    private BigDecimal hours;
    private boolean approved;
    private String note;
    private LocalDateTime createdAt;

    public VolunteerHour() {
    }

    public VolunteerHour(int id, int volunteerId, Integer eventId, LocalDate workDate, BigDecimal hours,
                         boolean approved, String note, LocalDateTime createdAt) {
        this.id = id;
        this.volunteerId = volunteerId;
        this.eventId = eventId;
        this.workDate = workDate;
        this.hours = hours;
        this.approved = approved;
        this.note = note;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getVolunteerId() {
        return volunteerId;
    }

    public void setVolunteerId(int volunteerId) {
        this.volunteerId = volunteerId;
    }

    public Integer getEventId() {
        return eventId;
    }

    public void setEventId(Integer eventId) {
        this.eventId = eventId;
    }

    public LocalDate getWorkDate() {
        return workDate;
    }

    public void setWorkDate(LocalDate workDate) {
        this.workDate = workDate;
    }

    public BigDecimal getHours() {
        return hours;
    }

    public void setHours(BigDecimal hours) {
        this.hours = hours;
    }

    public boolean isApproved() {
        return approved;
    }

    public void setApproved(boolean approved) {
        this.approved = approved;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
