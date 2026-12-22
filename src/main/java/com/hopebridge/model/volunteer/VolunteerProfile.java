package com.hopebridge.model.volunteer;

import java.util.ArrayList;
import java.util.List;

public class VolunteerProfile {
    private int userId;
    private List<Integer> skillIds = new ArrayList<>();
    private List<Integer> availabilitySlotIds = new ArrayList<>();
    private String notes;

    public VolunteerProfile() {
    }

    public VolunteerProfile(int userId, List<Integer> skillIds, List<Integer> availabilitySlotIds, String notes) {
        this.userId = userId;
        this.skillIds = new ArrayList<>(skillIds);
        this.availabilitySlotIds = new ArrayList<>(availabilitySlotIds);
        this.notes = notes;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public List<Integer> getSkillIds() {
        return skillIds;
    }

    public void setSkillIds(List<Integer> skillIds) {
        this.skillIds = new ArrayList<>(skillIds);
    }

    public List<Integer> getAvailabilitySlotIds() {
        return availabilitySlotIds;
    }

    public void setAvailabilitySlotIds(List<Integer> availabilitySlotIds) {
        this.availabilitySlotIds = new ArrayList<>(availabilitySlotIds);
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
