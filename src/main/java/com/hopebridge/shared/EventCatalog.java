package com.hopebridge.shared;

import com.hopebridge.model.event.Event;

import java.util.List;
import java.util.Optional;

public interface EventCatalog {
    List<Event> listPublishedEvents();

    Optional<Event> findById(int eventId);

    List<Event> listRecentEvents(int limit);

    int countEvents();
}
