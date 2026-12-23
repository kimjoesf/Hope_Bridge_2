package com.hopebridge.model.volunteer.iterator;

import com.hopebridge.model.volunteer.VolunteerProfile;

import java.util.ArrayList;
import java.util.List;

public class VolunteerRoster {
    private final List<VolunteerProfile> profiles = new ArrayList<>();

    public void add(VolunteerProfile profile) {
        if (profile == null) {
            throw new IllegalArgumentException("Volunteer profile must not be null");
        }
        profiles.add(profile);
    }

    public VolunteerIterator createIterator(Integer skillId, Integer slotId) {
        return new MatchingVolunteerIterator(profiles, skillId, slotId);
    }
}
