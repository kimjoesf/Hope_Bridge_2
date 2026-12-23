package com.hopebridge.model.volunteer.iterator;

import com.hopebridge.model.volunteer.VolunteerProfile;

public interface VolunteerIterator {
    boolean hasNext();

    VolunteerProfile next();
}
