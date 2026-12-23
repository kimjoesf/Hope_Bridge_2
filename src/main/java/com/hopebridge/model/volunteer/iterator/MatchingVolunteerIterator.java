package com.hopebridge.model.volunteer.iterator;

import com.hopebridge.model.volunteer.VolunteerProfile;

import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

public class MatchingVolunteerIterator implements VolunteerIterator {
    private final Iterator<VolunteerProfile> profiles;
    private final Integer skillId;
    private final Integer slotId;
    private VolunteerProfile nextProfile;
    private boolean nextReady;

    public MatchingVolunteerIterator(List<VolunteerProfile> profiles, Integer skillId, Integer slotId) {
        if (profiles == null) {
            throw new IllegalArgumentException("Profiles must not be null");
        }
        requirePositiveIfPresent(skillId, "Skill id");
        requirePositiveIfPresent(slotId, "Availability slot id");
        this.profiles = List.copyOf(profiles).iterator();
        this.skillId = skillId;
        this.slotId = slotId;
    }

    @Override
    public boolean hasNext() {
        if (nextReady) {
            return true;
        }
        while (profiles.hasNext()) {
            VolunteerProfile candidate = profiles.next();
            if (matches(candidate)) {
                nextProfile = candidate;
                nextReady = true;
                return true;
            }
        }
        return false;
    }

    @Override
    public VolunteerProfile next() {
        if (!hasNext()) {
            throw new NoSuchElementException("No matching volunteer remains");
        }
        VolunteerProfile result = nextProfile;
        nextProfile = null;
        nextReady = false;
        return result;
    }

    private boolean matches(VolunteerProfile profile) {
        return (skillId == null || profile.getSkillIds().contains(skillId))
                && (slotId == null || profile.getAvailabilitySlotIds().contains(slotId));
    }

    private static void requirePositiveIfPresent(Integer id, String label) {
        if (id != null && id <= 0) {
            throw new IllegalArgumentException(label + " must be positive");
        }
    }
}
