package com.hopebridge.service.core;

import com.hopebridge.database.Database;
import com.hopebridge.model.core.SystemModule;
import com.hopebridge.shared.ModuleSettings;
import com.hopebridge.shared.ValidationUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.EnumMap;
import java.util.Map;

/** Reads and changes which business modules are enabled (table module_settings). */
public class ModuleSettingsService implements ModuleSettings {
    private final Connection connection;

    public ModuleSettingsService() {
        this.connection = Database.getInstance().getConnection();
    }

    @Override
    public boolean isEnabled(SystemModule module) {
        ValidationUtil.requireNotNull(module, "Module");
        String sql = "SELECT enabled FROM module_settings WHERE module_name = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, module.name());
            try (ResultSet rs = statement.executeQuery()) {
                // A missing row means the module was never disabled.
                return !rs.next() || rs.getInt("enabled") == 1;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to read module settings", ex);
        }
    }

    @Override
    public void setEnabled(SystemModule module, boolean enabled) {
        ValidationUtil.requireNotNull(module, "Module");
        String sql = "INSERT INTO module_settings (module_name, enabled) VALUES (?, ?)"
                + " ON CONFLICT(module_name) DO UPDATE SET enabled = excluded.enabled";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, module.name());
            statement.setInt(2, enabled ? 1 : 0);
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to change module settings", ex);
        }
    }

    /** Every module with its current state, in enum order. */
    public Map<SystemModule, Boolean> getAllSettings() {
        Map<SystemModule, Boolean> settings = new EnumMap<>(SystemModule.class);
        for (SystemModule module : SystemModule.values()) {
            settings.put(module, isEnabled(module));
        }
        return settings;
    }
}
