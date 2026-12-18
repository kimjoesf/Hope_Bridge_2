package com.hopebridge.service.core;

import com.hopebridge.database.Database;
import com.hopebridge.factory.UserFactory;
import com.hopebridge.model.core.CommunicationChannel;
import com.hopebridge.model.core.Role;
import com.hopebridge.model.core.User;
import com.hopebridge.shared.DateTimeUtil;
import com.hopebridge.shared.UserGateway;
import com.hopebridge.shared.ValidationUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Registration, login and profile management for HopeBridge users.
 * Every User object read from the database is built by {@link UserFactory} (Factory pattern).
 */
public class AuthService implements UserGateway {
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final String SELECT_USERS = "SELECT id, full_name, email, password_hash, role, phone,"
            + " preferred_channel, active, created_at FROM users";

    private final Connection connection;
    private final UserFactory userFactory;

    public AuthService(UserFactory userFactory) {
        ValidationUtil.requireNotNull(userFactory, "User factory");
        this.userFactory = userFactory;
        this.connection = Database.getInstance().getConnection();
    }

    public User register(String fullName, String email, String password, String phone,
                         Role role, CommunicationChannel channel) {
        String name = ValidationUtil.requireNotBlank(fullName, "Full name");
        String normalizedEmail = normalizeEmail(email);
        ValidationUtil.requireValidEmail(normalizedEmail);
        validatePassword(password);
        ValidationUtil.requireNotNull(role, "Role");
        ValidationUtil.requireNotNull(channel, "Preferred channel");
        if (!role.isSelfRegistrable()) {
            throw new IllegalArgumentException("This role cannot self-register");
        }
        if (findByEmail(normalizedEmail).isPresent()) {
            throw new IllegalArgumentException("An account with this email already exists");
        }

        String passwordHash = PasswordUtil.hashPassword(password);
        LocalDateTime createdAt = LocalDateTime.now();
        String cleanPhone = blankToNull(phone);
        String sql = "INSERT INTO users (full_name, email, password_hash, role, phone, preferred_channel, active, created_at)"
                + " VALUES (?,?,?,?,?,?,1,?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.setString(2, normalizedEmail);
            statement.setString(3, passwordHash);
            statement.setString(4, role.name());
            statement.setString(5, cleanPhone);
            statement.setString(6, channel.name());
            statement.setString(7, DateTimeUtil.toDatabaseValue(createdAt));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new IllegalStateException("User was inserted but no id was returned");
                }
                return userFactory.createUser(keys.getInt(1), name, normalizedEmail, passwordHash, role,
                        cleanPhone, channel, true, createdAt);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to register user", ex);
        }
    }

    public User login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        Optional<User> found = findByEmail(normalizeEmail(email));
        if (found.isEmpty() || !PasswordUtil.verify(password, found.get().getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        User user = found.get();
        if (!user.isActive()) {
            throw new IllegalStateException("This account is deactivated");
        }
        return user;
    }

    public User updateProfile(int userId, String fullName, String phone, CommunicationChannel channel) {
        ValidationUtil.requirePositive(userId, "User id");
        String name = ValidationUtil.requireNotBlank(fullName, "Full name");
        ValidationUtil.requireNotNull(channel, "Preferred channel");
        String sql = "UPDATE users SET full_name = ?, phone = ?, preferred_channel = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, blankToNull(phone));
            statement.setString(3, channel.name());
            statement.setInt(4, userId);
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("User " + userId + " does not exist");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to update profile", ex);
        }
        return findById(userId).orElseThrow(() -> new IllegalStateException("User " + userId + " disappeared"));
    }

    public void changePassword(int userId, String currentPassword, String newPassword) {
        User user = findById(userId).orElseThrow(() -> new IllegalArgumentException("User does not exist"));
        if (currentPassword == null || !PasswordUtil.verify(currentPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }
        validatePassword(newPassword);
        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, PasswordUtil.hashPassword(newPassword));
            statement.setInt(2, userId);
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to change password", ex);
        }
    }

    // ---- UserGateway ----

    @Override
    public Optional<User> findById(int userId) {
        List<User> users = query(SELECT_USERS + " WHERE id = ?", List.of(userId));
        return users.isEmpty() ? Optional.empty() : Optional.of(users.get(0));
    }

    @Override
    public List<User> findActiveByIds(Collection<Integer> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyList();
        }
        String placeholders = String.join(",", Collections.nCopies(userIds.size(), "?"));
        return query(SELECT_USERS + " WHERE active = 1 AND id IN (" + placeholders + ") ORDER BY full_name",
                new ArrayList<>(userIds));
    }

    @Override
    public List<User> findActiveByRole(Role role) {
        ValidationUtil.requireNotNull(role, "Role");
        return query(SELECT_USERS + " WHERE active = 1 AND role = ? ORDER BY full_name", List.of(role.name()));
    }

    @Override
    public List<User> findAllActiveUsers() {
        return query(SELECT_USERS + " WHERE active = 1 ORDER BY full_name", List.of());
    }

    @Override
    public List<User> listAllUsers() {
        return query(SELECT_USERS + " ORDER BY id", List.of());
    }

    @Override
    public int countUsers() {
        try (PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM users");
             ResultSet rs = statement.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to count users", ex);
        }
    }

    @Override
    public void setUserActive(int userId, boolean active) {
        ValidationUtil.requirePositive(userId, "User id");
        try (PreparedStatement statement = connection.prepareStatement("UPDATE users SET active = ? WHERE id = ?")) {
            statement.setInt(1, active ? 1 : 0);
            statement.setInt(2, userId);
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("User " + userId + " does not exist");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to change user status", ex);
        }
    }

    // ---- helpers ----

    private Optional<User> findByEmail(String normalizedEmail) {
        List<User> users = query(SELECT_USERS + " WHERE lower(email) = ?", List.of(normalizedEmail));
        return users.isEmpty() ? Optional.empty() : Optional.of(users.get(0));
    }

    private List<User> query(String sql, List<?> parameters) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                List<User> users = new ArrayList<>();
                while (rs.next()) {
                    users.add(mapRow(rs));
                }
                return users;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load users", ex);
        }
    }

    /** The only place users are built from database rows: always through the factory. */
    private User mapRow(ResultSet rs) throws SQLException {
        return userFactory.createUser(
                rs.getInt("id"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("password_hash"),
                Role.valueOf(rs.getString("role")),
                rs.getString("phone"),
                CommunicationChannel.valueOf(rs.getString("preferred_channel")),
                rs.getInt("active") == 1,
                DateTimeUtil.dateTimeFromDatabase(rs.getString("created_at")));
    }

    private static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    private static void validatePassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
