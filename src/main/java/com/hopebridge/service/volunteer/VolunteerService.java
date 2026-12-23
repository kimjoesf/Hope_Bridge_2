package com.hopebridge.service.volunteer;

import com.hopebridge.database.Database;
import com.hopebridge.model.core.LookupType;
import com.hopebridge.model.volunteer.VolunteerAssignment;
import com.hopebridge.model.volunteer.VolunteerAssignmentStatus;
import com.hopebridge.model.volunteer.VolunteerHour;
import com.hopebridge.model.volunteer.VolunteerProfile;
import com.hopebridge.shared.DateTimeUtil;
import com.hopebridge.shared.LookupCatalog;
import com.hopebridge.shared.ValidationUtil;
import com.hopebridge.shared.VolunteerEventQueries;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Owns volunteer_profiles, volunteer_profile_skills, volunteer_profile_availability,
 * volunteer_assignments, and volunteer_hours. Does not query another module's tables.
 */
public class VolunteerService implements VolunteerEventQueries {
    private static final BigDecimal MAX_HOURS_PER_ENTRY = new BigDecimal("24");

    private final Connection connection;
    private final LookupCatalog lookupCatalog;

    public VolunteerService(LookupCatalog lookupCatalog) {
        ValidationUtil.requireNotNull(lookupCatalog, "Lookup catalog");
        this.lookupCatalog = lookupCatalog;
        this.connection = Database.getInstance().getConnection();
    }

    // ---------- VolunteerEventQueries (used by event observers and admin) ----------

    /**
     * Volunteers who have a profile row. Registration does not create that row,
     * so a newly registered volunteer appears here after {@link #ensureProfile(int)}.
     */
    @Override
    public List<Integer> listActiveVolunteerUserIds() {
        String sql = "SELECT user_id FROM volunteer_profiles ORDER BY user_id";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Integer> ids = new ArrayList<>();
            while (rs.next()) {
                ids.add(rs.getInt("user_id"));
            }
            return ids;
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to list active volunteer user ids", ex);
        }
    }

    @Override
    public List<Integer> findAssignedVolunteerIds(int eventId) {
        ValidationUtil.requirePositive(eventId, "Event id");
        String sql = """
                SELECT volunteer_id FROM volunteer_assignments
                WHERE event_id = ? AND status = 'ASSIGNED'
                ORDER BY volunteer_id
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, eventId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Integer> ids = new ArrayList<>();
                while (rs.next()) {
                    ids.add(rs.getInt("volunteer_id"));
                }
                return ids;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to list assigned volunteers for event " + eventId, ex);
        }
    }

    @Override
    public int countVolunteers() {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM volunteer_profiles");
             ResultSet rs = statement.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to count volunteers", ex);
        }
    }

    // ---------- Profiles ----------

    /** Creates an empty profile the first time a volunteer opens the tab. */
    public VolunteerProfile ensureProfile(int userId) {
        ValidationUtil.requirePositive(userId, "User id");
        Optional<VolunteerProfile> existing = findProfile(userId);
        if (existing.isPresent()) {
            return existing.get();
        }
        String sql = "INSERT INTO volunteer_profiles (user_id, notes) VALUES (?, NULL)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to create volunteer profile", ex);
        }
        return findProfile(userId).orElseThrow(
                () -> new IllegalStateException("Volunteer profile was inserted but could not be loaded"));
    }

    public Optional<VolunteerProfile> findProfile(int userId) {
        ValidationUtil.requirePositive(userId, "User id");
        String sql = "SELECT user_id, notes FROM volunteer_profiles WHERE user_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                VolunteerProfile profile = new VolunteerProfile();
                profile.setUserId(rs.getInt("user_id"));
                profile.setNotes(rs.getString("notes"));
                profile.setSkillIds(loadIntList(
                        "SELECT skill_id FROM volunteer_profile_skills WHERE user_id = ? ORDER BY skill_id",
                        userId));
                profile.setAvailabilitySlotIds(loadIntList(
                        "SELECT slot_id FROM volunteer_profile_availability WHERE user_id = ? ORDER BY slot_id",
                        userId));
                return Optional.of(profile);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load volunteer profile", ex);
        }
    }

    public List<VolunteerProfile> listProfiles() {
        String sql = "SELECT user_id FROM volunteer_profiles ORDER BY user_id";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<VolunteerProfile> profiles = new ArrayList<>();
            while (rs.next()) {
                findProfile(rs.getInt("user_id")).ifPresent(profiles::add);
            }
            return profiles;
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to list volunteer profiles", ex);
        }
    }

    public void saveProfile(VolunteerProfile profile) {
        ValidationUtil.requireNotNull(profile, "Volunteer profile");
        ValidationUtil.requirePositive(profile.getUserId(), "User id");
        requireLookupIds(LookupType.SKILL, profile.getSkillIds(), "Skill");
        requireLookupIds(LookupType.AVAILABILITY_SLOT, profile.getAvailabilitySlotIds(), "Availability slot");

        String notes = blankToNull(profile.getNotes());
        String upsert = """
                INSERT INTO volunteer_profiles (user_id, notes) VALUES (?, ?)
                ON CONFLICT(user_id) DO UPDATE SET notes = excluded.notes
                """;
        try (PreparedStatement statement = connection.prepareStatement(upsert)) {
            statement.setInt(1, profile.getUserId());
            statement.setString(2, notes);
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to save volunteer profile", ex);
        }

        replaceJoinRows("DELETE FROM volunteer_profile_skills WHERE user_id = ?",
                "INSERT INTO volunteer_profile_skills (user_id, skill_id) VALUES (?, ?)",
                profile.getUserId(), profile.getSkillIds());
        replaceJoinRows("DELETE FROM volunteer_profile_availability WHERE user_id = ?",
                "INSERT INTO volunteer_profile_availability (user_id, slot_id) VALUES (?, ?)",
                profile.getUserId(), profile.getAvailabilitySlotIds());
    }

    // ---------- Assignments (Command execute/undo calls these) ----------

    public VolunteerAssignment assignVolunteer(int eventId, int volunteerId, String task) {
        ValidationUtil.requirePositive(eventId, "Event id");
        ValidationUtil.requirePositive(volunteerId, "Volunteer id");
        String cleanTask = ValidationUtil.requireNotBlank(task, "Task");
        ensureProfile(volunteerId);

        LocalDateTime assignedAt = LocalDateTime.now();
        String sql = """
                INSERT INTO volunteer_assignments (event_id, volunteer_id, task, status, assigned_at)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, eventId);
            statement.setInt(2, volunteerId);
            statement.setString(3, cleanTask);
            statement.setString(4, VolunteerAssignmentStatus.ASSIGNED.name());
            statement.setString(5, DateTimeUtil.toDatabaseValue(assignedAt));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new IllegalStateException("Assignment was inserted but no id was returned");
                }
                return new VolunteerAssignment(keys.getInt(1), eventId, volunteerId, cleanTask,
                        VolunteerAssignmentStatus.ASSIGNED, assignedAt);
            }
        } catch (SQLException ex) {
            if (isUniqueConstraint(ex)) {
                throw new IllegalArgumentException("This volunteer is already assigned to that event");
            }
            throw new IllegalStateException("Unable to assign volunteer", ex);
        }
    }

    /** Deletes the row so undo of assign, or undo of remove via restore, can reuse the unique pair. */
    public VolunteerAssignment removeAssignment(int assignmentId) {
        VolunteerAssignment existing = findAssignment(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Assignment was not found"));
        String sql = "DELETE FROM volunteer_assignments WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, assignmentId);
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("Assignment was not found");
            }
            return existing;
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to remove assignment", ex);
        }
    }

    /** Restores a snapshot produced by {@link #removeAssignment(int)} when Command undo runs. */
    public VolunteerAssignment restoreAssignment(VolunteerAssignment assignment) {
        ValidationUtil.requireNotNull(assignment, "Assignment");
        ValidationUtil.requirePositive(assignment.getEventId(), "Event id");
        ValidationUtil.requirePositive(assignment.getVolunteerId(), "Volunteer id");
        String cleanTask = ValidationUtil.requireNotBlank(assignment.getTask(), "Task");
        VolunteerAssignmentStatus status = assignment.getStatus() == null
                ? VolunteerAssignmentStatus.ASSIGNED
                : assignment.getStatus();
        LocalDateTime assignedAt = assignment.getAssignedAt() == null
                ? LocalDateTime.now()
                : assignment.getAssignedAt();

        if (assignment.getId() > 0) {
            String sql = """
                    INSERT INTO volunteer_assignments (id, event_id, volunteer_id, task, status, assigned_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, assignment.getId());
                statement.setInt(2, assignment.getEventId());
                statement.setInt(3, assignment.getVolunteerId());
                statement.setString(4, cleanTask);
                statement.setString(5, status.name());
                statement.setString(6, DateTimeUtil.toDatabaseValue(assignedAt));
                statement.executeUpdate();
                return assignment;
            } catch (SQLException ex) {
                if (isUniqueConstraint(ex)) {
                    throw new IllegalArgumentException("This volunteer is already assigned to that event");
                }
                throw new IllegalStateException("Unable to restore assignment", ex);
            }
        }
        return assignVolunteer(assignment.getEventId(), assignment.getVolunteerId(), cleanTask);
    }

    public void completeAssignment(int assignmentId) {
        ValidationUtil.requirePositive(assignmentId, "Assignment id");
        String sql = "UPDATE volunteer_assignments SET status = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, VolunteerAssignmentStatus.COMPLETED.name());
            statement.setInt(2, assignmentId);
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("Assignment was not found");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to complete assignment", ex);
        }
    }

    public Optional<VolunteerAssignment> findAssignment(int assignmentId) {
        ValidationUtil.requirePositive(assignmentId, "Assignment id");
        String sql = "SELECT * FROM volunteer_assignments WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, assignmentId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapAssignment(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load assignment", ex);
        }
    }

    public List<VolunteerAssignment> listAssignmentsForVolunteer(int volunteerId) {
        ValidationUtil.requirePositive(volunteerId, "Volunteer id");
        return queryAssignments(
                "SELECT * FROM volunteer_assignments WHERE volunteer_id = ? ORDER BY assigned_at DESC",
                volunteerId);
    }

    public List<VolunteerAssignment> listAssignmentsForEvent(int eventId) {
        ValidationUtil.requirePositive(eventId, "Event id");
        return queryAssignments(
                "SELECT * FROM volunteer_assignments WHERE event_id = ? ORDER BY assigned_at DESC",
                eventId);
    }

    public List<VolunteerAssignment> listAssignments() {
        return queryAssignments("SELECT * FROM volunteer_assignments ORDER BY assigned_at DESC");
    }

    // ---------- Hours and certificates ----------

    public VolunteerHour logHours(VolunteerHour hour) {
        ValidationUtil.requireNotNull(hour, "Volunteer hours");
        ValidationUtil.requirePositive(hour.getVolunteerId(), "Volunteer id");
        ValidationUtil.requireNotNull(hour.getWorkDate(), "Work date");
        requireHoursValue(hour.getHours());
        ensureProfile(hour.getVolunteerId());
        if (hour.getCreatedAt() == null) {
            hour.setCreatedAt(LocalDateTime.now());
        }

        String sql = """
                INSERT INTO volunteer_hours
                    (volunteer_id, event_id, work_date, hours, approved, note, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, hour.getVolunteerId());
            if (hour.getEventId() == null || hour.getEventId() <= 0) {
                statement.setNull(2, Types.INTEGER);
            } else {
                statement.setInt(2, hour.getEventId());
            }
            statement.setString(3, DateTimeUtil.toDatabaseValue(hour.getWorkDate()));
            statement.setBigDecimal(4, hour.getHours());
            statement.setInt(5, hour.isApproved() ? 1 : 0);
            statement.setString(6, blankToNull(hour.getNote()));
            statement.setString(7, DateTimeUtil.toDatabaseValue(hour.getCreatedAt()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new IllegalStateException("Hours were inserted but no id was returned");
                }
                hour.setId(keys.getInt(1));
                return hour;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to log volunteer hours", ex);
        }
    }

    public void setHoursApproved(int hourId, boolean approved) {
        ValidationUtil.requirePositive(hourId, "Hours id");
        String sql = "UPDATE volunteer_hours SET approved = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, approved ? 1 : 0);
            statement.setInt(2, hourId);
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("Hours entry was not found");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to update hours approval", ex);
        }
    }

    public List<VolunteerHour> listHoursForVolunteer(int volunteerId) {
        ValidationUtil.requirePositive(volunteerId, "Volunteer id");
        return queryHours(
                "SELECT * FROM volunteer_hours WHERE volunteer_id = ? ORDER BY work_date DESC, id DESC",
                volunteerId);
    }

    public List<VolunteerHour> listHours() {
        return queryHours("SELECT * FROM volunteer_hours ORDER BY work_date DESC, id DESC");
    }

    public BigDecimal sumApprovedHours(int volunteerId) {
        ValidationUtil.requirePositive(volunteerId, "Volunteer id");
        String sql = """
                SELECT COALESCE(SUM(hours), 0) FROM volunteer_hours
                WHERE volunteer_id = ? AND approved = 1
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, volunteerId);
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                BigDecimal total = rs.getBigDecimal(1);
                return total == null ? BigDecimal.ZERO : total;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to sum approved hours", ex);
        }
    }

    /**
     * Printable certificate body. The controller supplies the display name
     * because this service does not read the users table.
     */
    public String generateCertificateText(int volunteerId, String volunteerName) {
        ValidationUtil.requirePositive(volunteerId, "Volunteer id");
        String name = ValidationUtil.requireNotBlank(volunteerName, "Volunteer name");
        BigDecimal hours = sumApprovedHours(volunteerId);
        return """
                HOPEBRIDGE
                Certificate of Volunteer Service

                This certifies that
                %s
                has contributed %s approved volunteer hours.

                Date: %s
                """.formatted(name, hours.toPlainString(), DateTimeUtil.toDatabaseValue(LocalDate.now()));
    }

    // ---------- Mapping and helpers ----------

    private List<Integer> loadIntList(String sql, int userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Integer> values = new ArrayList<>();
                while (rs.next()) {
                    values.add(rs.getInt(1));
                }
                return values;
            }
        }
    }

    private void replaceJoinRows(String deleteSql, String insertSql, int userId, List<Integer> ids) {
        try (PreparedStatement delete = connection.prepareStatement(deleteSql)) {
            delete.setInt(1, userId);
            delete.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to update volunteer profile selections", ex);
        }
        if (ids == null || ids.isEmpty()) {
            return;
        }
        try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
            for (Integer id : ids) {
                insert.setInt(1, userId);
                insert.setInt(2, id);
                insert.addBatch();
            }
            insert.executeBatch();
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to update volunteer profile selections", ex);
        }
    }

    private void requireLookupIds(LookupType type, List<Integer> ids, String fieldName) {
        if (ids == null) {
            return;
        }
        for (Integer id : ids) {
            ValidationUtil.requireNotNull(id, fieldName + " id");
            ValidationUtil.requirePositive(id, fieldName + " id");
            if (lookupCatalog.findById(type, id).isEmpty()) {
                throw new IllegalArgumentException(fieldName + " was not found");
            }
        }
    }

    private List<VolunteerAssignment> queryAssignments(String sql, Integer... params) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setInt(i + 1, params[i]);
            }
            try (ResultSet rs = statement.executeQuery()) {
                List<VolunteerAssignment> assignments = new ArrayList<>();
                while (rs.next()) {
                    assignments.add(mapAssignment(rs));
                }
                return assignments;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load volunteer assignments", ex);
        }
    }

    private VolunteerAssignment mapAssignment(ResultSet rs) throws SQLException {
        return new VolunteerAssignment(
                rs.getInt("id"),
                rs.getInt("event_id"),
                rs.getInt("volunteer_id"),
                rs.getString("task"),
                VolunteerAssignmentStatus.valueOf(rs.getString("status")),
                DateTimeUtil.dateTimeFromDatabase(rs.getString("assigned_at")));
    }

    private List<VolunteerHour> queryHours(String sql, Integer... params) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setInt(i + 1, params[i]);
            }
            try (ResultSet rs = statement.executeQuery()) {
                List<VolunteerHour> hours = new ArrayList<>();
                while (rs.next()) {
                    hours.add(mapHour(rs));
                }
                return hours;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load volunteer hours", ex);
        }
    }

    private VolunteerHour mapHour(ResultSet rs) throws SQLException {
        int eventId = rs.getInt("event_id");
        Integer eventIdValue = rs.wasNull() ? null : eventId;
        return new VolunteerHour(
                rs.getInt("id"),
                rs.getInt("volunteer_id"),
                eventIdValue,
                DateTimeUtil.dateFromDatabase(rs.getString("work_date")),
                rs.getBigDecimal("hours"),
                rs.getInt("approved") == 1,
                rs.getString("note"),
                DateTimeUtil.dateTimeFromDatabase(rs.getString("created_at")));
    }

    private static void requireHoursValue(BigDecimal hours) {
        ValidationUtil.requirePositive(hours, "Hours");
        if (hours.compareTo(MAX_HOURS_PER_ENTRY) > 0) {
            throw new IllegalArgumentException("Hours must be 24 or less");
        }
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static boolean isUniqueConstraint(SQLException ex) {
        String message = ex.getMessage();
        return message != null && message.toLowerCase().contains("unique");
    }
}
