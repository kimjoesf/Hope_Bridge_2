package com.hopebridge.service.core;

import com.hopebridge.database.Database;
import com.hopebridge.model.core.LookupItem;
import com.hopebridge.model.core.LookupType;
import com.hopebridge.shared.LookupCatalog;
import com.hopebridge.shared.ValidationUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * CRUD for the five lookup tables. The table name always comes from {@link LookupType#getTableName()},
 * an enum constant, so concatenating it into SQL is safe. Every value goes through a PreparedStatement.
 */
public class LookupService implements LookupCatalog {
    private final Connection connection;

    public LookupService() {
        this.connection = Database.getInstance().getConnection();
    }

    @Override
    public List<LookupItem> getActiveItems(LookupType type) {
        return queryList("SELECT * FROM " + table(type) + " WHERE active = 1 ORDER BY name");
    }

    @Override
    public Optional<LookupItem> findById(LookupType type, int id) {
        try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM " + table(type) + " WHERE id = ?")) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load " + type.getLabel(), ex);
        }
    }

    /** All rows, including inactive ones, for the admin screen. */
    public List<LookupItem> listAll(LookupType type) {
        return queryList("SELECT * FROM " + table(type) + " ORDER BY name");
    }

    public LookupItem create(LookupType type, String name, String description) {
        String cleanName = ValidationUtil.requireNotBlank(name, "Name");
        String cleanDescription = blankToNull(description);
        String sql = "INSERT INTO " + table(type) + " (name, description, active) VALUES (?, ?, 1)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, cleanName);
            statement.setString(2, cleanDescription);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new IllegalStateException("Lookup value was inserted but no id was returned");
                }
                return new LookupItem(keys.getInt(1), cleanName, cleanDescription, true);
            }
        } catch (SQLException ex) {
            throw translate(ex, type, cleanName, "create");
        }
    }

    public void update(LookupType type, LookupItem item) {
        ValidationUtil.requireNotNull(item, "Lookup value");
        ValidationUtil.requirePositive(item.getId(), "Lookup id");
        String cleanName = ValidationUtil.requireNotBlank(item.getName(), "Name");
        String sql = "UPDATE " + table(type) + " SET name = ?, description = ?, active = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, cleanName);
            statement.setString(2, blankToNull(item.getDescription()));
            statement.setInt(3, item.isActive() ? 1 : 0);
            statement.setInt(4, item.getId());
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("This " + type.getLabel() + " no longer exists");
            }
        } catch (SQLException ex) {
            throw translate(ex, type, cleanName, "update");
        }
    }

    /**
     * Deletes the row. If another module's table still references it (foreign key),
     * the row is deactivated instead.
     *
     * @return true if the row was really deleted, false if it was deactivated because it is in use
     */
    public boolean delete(LookupType type, int id) {
        ValidationUtil.requirePositive(id, "Lookup id");
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM " + table(type) + " WHERE id = ?")) {
            statement.setInt(1, id);
            statement.executeUpdate();
            return true;
        } catch (SQLException ex) {
            if (!isForeignKeyViolation(ex)) {
                throw new IllegalStateException("Unable to delete " + type.getLabel(), ex);
            }
        }
        deactivate(type, id);
        return false;
    }

    private void deactivate(LookupType type, int id) {
        try (PreparedStatement statement = connection.prepareStatement("UPDATE " + table(type) + " SET active = 0 WHERE id = ?")) {
            statement.setInt(1, id);
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to deactivate " + type.getLabel(), ex);
        }
    }

    private List<LookupItem> queryList(String sql) {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<LookupItem> items = new ArrayList<>();
            while (rs.next()) {
                items.add(mapRow(rs));
            }
            return items;
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load lookup values", ex);
        }
    }

    private LookupItem mapRow(ResultSet rs) throws SQLException {
        return new LookupItem(rs.getInt("id"), rs.getString("name"), rs.getString("description"), rs.getInt("active") == 1);
    }

    private static String table(LookupType type) {
        ValidationUtil.requireNotNull(type, "Lookup type");
        return type.getTableName();
    }

    // SQLite reports every constraint failure as error code 19, so the message decides which one it was.
    private static boolean isForeignKeyViolation(SQLException ex) {
        return ex.getMessage() != null && ex.getMessage().toUpperCase().contains("FOREIGN KEY");
    }

    private static boolean isUniqueViolation(SQLException ex) {
        return ex.getMessage() != null && ex.getMessage().toUpperCase().contains("UNIQUE");
    }

    private static RuntimeException translate(SQLException ex, LookupType type, String name, String action) {
        if (isUniqueViolation(ex)) {
            return new IllegalArgumentException("A " + type.getLabel() + " named \"" + name + "\" already exists");
        }
        return new IllegalStateException("Unable to " + action + " " + type.getLabel(), ex);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
