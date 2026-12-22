package com.hopebridge.service.event;

import com.hopebridge.database.Database;
import com.hopebridge.shared.DateTimeUtil;
import com.hopebridge.model.event.Event;
import com.hopebridge.model.event.EventLifecycleStatus;
import com.hopebridge.model.event.EventRegistration;
import com.hopebridge.model.event.observer.EventChangeType;
import com.hopebridge.model.event.observer.EventObserver;
import com.hopebridge.model.event.observer.EventSubject;
import com.hopebridge.model.event.state.EventState;
import com.hopebridge.model.event.state.CancelledState;
import com.hopebridge.model.event.state.CompletedState;
import com.hopebridge.model.event.state.DraftState;
import com.hopebridge.model.event.state.PublishedState;
import com.hopebridge.shared.EventCatalog;
import com.hopebridge.shared.ValidationUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Owns the events and event_registrations tables. */
public class EventService implements EventCatalog, EventSubject {
    private static final String SELECT_EVENTS = """
            SELECT e.*, COUNT(r.id) AS registered_count
            FROM events e
            LEFT JOIN event_registrations r ON r.event_id = e.id
            """;
    private final Connection connection;
    private final List<EventObserver> observers = new ArrayList<>();

    public EventService() {
        this.connection = Database.getInstance().getConnection();
    }

    // ---------- Observer subject ----------

    @Override
    public void addObserver(EventObserver observer) {
        observers.add(observer);
    }

    @Override
    public void notifyObservers(Event event, EventChangeType changeType) {
        List<Integer> registeredUserIds = getRegisteredUserIds(event.getId());
        for (EventObserver observer : observers) {
            observer.update(event, changeType, registeredUserIds);
        }
    }

    // ---------- EventCatalog (used by volunteer and admin modules) ----------

    @Override
    public List<Event> listPublishedEvents() {
        return queryEvents(SELECT_EVENTS + "WHERE e.lifecycle_status = 'PUBLISHED' GROUP BY e.id ORDER BY e.starts_at");
    }

    @Override
    public Optional<Event> findById(int eventId) {
        return queryEvents(SELECT_EVENTS + "WHERE e.id = ? GROUP BY e.id", eventId).stream().findFirst();
    }

    @Override
    public List<Event> listRecentEvents(int limit) {
        ValidationUtil.requirePositive(limit, "limit");
        return queryEvents(SELECT_EVENTS + "GROUP BY e.id ORDER BY e.created_at DESC LIMIT ?", limit);
    }

    @Override
    public int countEvents() {
        try (PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM events");
             ResultSet rs = statement.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to count events", ex);
        }
    }

    // ---------- Event management (admin) ----------

    /** All events, newest first. */
    public List<Event> listAllEvents() {
        return queryEvents(SELECT_EVENTS + "GROUP BY e.id ORDER BY e.starts_at DESC");
    }

    /** Validates and inserts the event as DRAFT; returns the new id. */
    public int createEvent(Event event) {
        validate(event);
        event.setState(new DraftState());
        event.setCreatedAt(LocalDateTime.now());
        String sql = """
                INSERT INTO events (title, description, category_id, location, starts_at, capacity, lifecycle_status, created_by, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, event.getTitle());
            statement.setString(2, event.getDescription());
            statement.setInt(3, event.getCategoryId());
            statement.setString(4, event.getLocation());
            statement.setString(5, DateTimeUtil.toDatabaseValue(event.getStartsAt()));
            statement.setInt(6, event.getCapacity());
            statement.setString(7, event.getLifecycleStatus().name());
            statement.setInt(8, event.getCreatedBy());
            statement.setString(9, DateTimeUtil.toDatabaseValue(event.getCreatedAt()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                event.setId(keys.getInt(1));
                return event.getId();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to save event", ex);
        }
        
    }

    /**
     * Rejects the edit unless canEdit() and capacity >= registeredCount.
     * Notifies UPDATED only when the event is PUBLISHED.
     */
    public void updateEvent(Event event) {
        validate(event);
        Event existingEvent = requireEvent(event.getId());
        if (!existingEvent.canEdit()) {
            throw new IllegalStateException("A " + existingEvent.getLifecycleStatus() + " event cannot be edited");
        }
        if (event.getCapacity() < existingEvent.getRegisteredCount()) {
            throw new IllegalArgumentException("Capacity cannot be lower than the "
                    + existingEvent.getRegisteredCount() + " people already registered");
        }
        String sql = """
                UPDATE events
                SET title = ?, description = ?, category_id = ?, location = ?, starts_at = ?, capacity = ?, updated_at = ?
                WHERE id = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, event.getTitle());
            statement.setString(2, event.getDescription());
            statement.setInt(3, event.getCategoryId());
            statement.setString(4, event.getLocation());
            statement.setString(5, DateTimeUtil.toDatabaseValue(event.getStartsAt()));
            statement.setInt(6, event.getCapacity());
            statement.setString(7, DateTimeUtil.toDatabaseValue(LocalDateTime.now()));
            statement.setInt(8, event.getId());
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to update event", ex);
        }
        if (existingEvent.getLifecycleStatus() == EventLifecycleStatus.PUBLISHED) {
            notifyObservers(requireEvent(event.getId()), EventChangeType.UPDATED);
        }
    }

    /** event.publish(), save the status, notify PUBLISHED. */
    public void publishEvent(int eventId) {
        Event event = requireEvent(eventId);
        event.publish();
        saveLifecycleStatus(event);
        notifyObservers(event, EventChangeType.PUBLISHED);
    }

    /** event.cancel(), save the status, notify CANCELLED. */
    public void cancelEvent(int eventId) {
        Event event = requireEvent(eventId);
        event.cancel();
        saveLifecycleStatus(event);
        notifyObservers(event, EventChangeType.CANCELLED);
    }

    /** event.complete(), save the status. No notification. */
    public void completeEvent(int eventId) {
        Event event = requireEvent(eventId);
        event.complete();
        saveLifecycleStatus(event);
    }

    /** Only for PUBLISHED events; notify REMINDER. */
    public void sendReminder(int eventId) {
        Event event = requireEvent(eventId);
        if (event.getLifecycleStatus() != EventLifecycleStatus.PUBLISHED) {
            throw new IllegalStateException("Reminders cannot be sent for a " + event.getLifecycleStatus() + " event");
        }
        notifyObservers(event, EventChangeType.REMINDER);
    }

    // ---------- Registration, tickets, attendance ----------

    /** Requires event.canRegister(); inserts a row with a new ticket code. Duplicate -> "already registered". */
    public EventRegistration register(int eventId, int userId) {
        Event event = requireEvent(eventId);
        if (getRegisteredUserIds(eventId).contains(userId)) {
            throw new IllegalArgumentException("You are already registered for this event");
        }
        if (!event.canRegister()) {
            throw new IllegalStateException("Event cannot be registered for");
        }
        EventRegistration registration = new EventRegistration();
        registration.setEventId(eventId);
        registration.setUserId(userId);
        registration.setTicketCode(generateTicketCode(eventId));
        registration.setAttended(false);
        registration.setRegisteredAt(LocalDateTime.now());
        String sql = "INSERT INTO event_registrations (event_id, user_id, ticket_code, attended, registered_at)"
                + " VALUES (?, ?, ?, 0, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, eventId);
            statement.setInt(2, userId);
            statement.setString(3, registration.getTicketCode());
            statement.setString(4, DateTimeUtil.toDatabaseValue(registration.getRegisteredAt()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                registration.setId(keys.getInt(1));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to save registration", ex);
        }
        return registration;
    }

    public List<EventRegistration> listRegistrations(int eventId) {
        String sql = "SELECT * FROM event_registrations WHERE event_id = ? ORDER BY registered_at";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, eventId);
            try (ResultSet rs = statement.executeQuery()) {
                List<EventRegistration> registrations = new ArrayList<>();
                while (rs.next()) {
                    registrations.add(mapRegistration(rs));
                }
                return registrations;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load registrations for event " + eventId, ex);
        }
    }

    /** The current user's tickets. */
    public List<EventRegistration> listRegistrationsForUser(int userId) {
        String sql = "SELECT * FROM event_registrations WHERE user_id = ? ORDER BY registered_at DESC";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                List<EventRegistration> registrations = new ArrayList<>();
                while (rs.next()) {
                    registrations.add(mapRegistration(rs));
                }
                return registrations;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load registrations for user " + userId, ex);
        }
    }

    public List<Integer> getRegisteredUserIds(int eventId) {
        String sql = "SELECT user_id FROM event_registrations WHERE event_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, eventId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Integer> userIds = new ArrayList<>();
                while (rs.next()) {
                    userIds.add(rs.getInt("user_id"));
                }
                return userIds;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load registrations for event " + eventId, ex);
        }
    }

    /** Allowed only for PUBLISHED or COMPLETED events. */
    public void markAttendance(int registrationId, boolean attended) {
        int eventId;
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT event_id FROM event_registrations WHERE id = ?")) {
            statement.setInt(1, registrationId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Registration not found");
                }
                eventId = rs.getInt("event_id");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load registration " + registrationId, ex);
        }

        EventLifecycleStatus status = requireEvent(eventId).getLifecycleStatus();
        if (status != EventLifecycleStatus.PUBLISHED && status != EventLifecycleStatus.COMPLETED) {
            throw new IllegalStateException("Attendance cannot be marked for a " + status + " event");
        }

        String sql = "UPDATE event_registrations SET attended = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, attended? 1 : 0);
            statement.setInt(2, registrationId);
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to update attendance for registration " + registrationId, ex);
        }
    }

    // ---------- Helpers ----------

    private void validate(Event event) {
        ValidationUtil.requireNotNull(event, "Event");
        event.setTitle(ValidationUtil.requireNotBlank(event.getTitle(), "Title"));
        event.setLocation(ValidationUtil.requireNotBlank(event.getLocation(), "Location"));
        ValidationUtil.requireNotNull(event.getStartsAt(), "Start date");
        ValidationUtil.requirePositive(event.getCapacity(), "Capacity");
        ValidationUtil.requirePositive(event.getCategoryId(), "Category");
    }

    /** Loads the event or throws IllegalArgumentException("Event not found"). */
    private Event requireEvent(int eventId) {
        return findById(eventId).orElseThrow(() -> new IllegalArgumentException("Event not found"));
    }

    /** UPDATE events SET lifecycle_status = ?, updated_at = ? WHERE id = ? */
    private void saveLifecycleStatus(Event event) {
        String sql = "UPDATE events SET lifecycle_status = ?, updated_at = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, event.getLifecycleStatus().name());
            statement.setString(2, DateTimeUtil.toDatabaseValue(LocalDateTime.now()));
            statement.setInt(3, event.getId());
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to save status for event " + event.getId(), ex);
        }
    }

    /** Rebuilds the State object from the stored status (switch on the enum). */
    private EventState stateFor(EventLifecycleStatus status) {
        return switch (status) {
            case DRAFT -> new DraftState();
            case PUBLISHED -> new PublishedState();
            case CANCELLED -> new CancelledState();
            case COMPLETED -> new CompletedState();
        };
    }

    private String generateTicketCode(int eventId) {
        return "EVT" + eventId + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    /** Expects a registered_count column from the LEFT JOIN / COUNT query; must call setState(stateFor(...)). */
    private Event mapEvent(ResultSet rs) throws SQLException {
        Event event = new Event();
        event.setId(rs.getInt("id"));
        event.setTitle(rs.getString("title"));
        event.setDescription(rs.getString("description"));
        event.setCategoryId(rs.getInt("category_id"));
        event.setLocation(rs.getString("location"));
        event.setStartsAt(DateTimeUtil.dateTimeFromDatabase(rs.getString("starts_at")));
        event.setCapacity(rs.getInt("capacity"));
        event.setRegisteredCount(rs.getInt("registered_count"));
        event.setCreatedBy(rs.getInt("created_by"));
        event.setCreatedAt(DateTimeUtil.dateTimeFromDatabase(rs.getString("created_at")));
        event.setUpdatedAt(DateTimeUtil.dateTimeFromDatabase(rs.getString("updated_at")));
        event.setState(stateFor(EventLifecycleStatus.valueOf(rs.getString("lifecycle_status"))));
        return event;
    }

    private List<Event> queryEvents(String sql, Object... params) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = statement.executeQuery()) {
                List<Event> events = new ArrayList<>();
                while (rs.next()) {
                    events.add(mapEvent(rs));
                }
                return events;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load events", ex);
        }
    }

    private EventRegistration mapRegistration(ResultSet rs) throws SQLException {
        EventRegistration registration = new EventRegistration();
        registration.setId(rs.getInt("id"));
        registration.setEventId(rs.getInt("event_id"));
        registration.setUserId(rs.getInt("user_id"));
        registration.setTicketCode(rs.getString("ticket_code"));
        registration.setAttended(rs.getBoolean("attended"));
        registration.setRegisteredAt(DateTimeUtil.dateTimeFromDatabase(rs.getString("registered_at")));
        return registration;
    }
}
