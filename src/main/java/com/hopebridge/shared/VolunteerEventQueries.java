package com.hopebridge.shared;

import java.util.List;

public interface VolunteerEventQueries {
    List<Integer> listActiveVolunteerUserIds();

    List<Integer> findAssignedVolunteerIds(int eventId);

    int countVolunteers();
}
