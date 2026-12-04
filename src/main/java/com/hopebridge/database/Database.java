package com.hopebridge.database;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class Database {
    private static final String DATABASE_FILE = "data/hopebridge.db";
    private static Database instance;

    private final Connection connection;

    private Database() {
        try {
            Path databasePath = Path.of(DATABASE_FILE);
            if (databasePath.getParent() != null) {
                Files.createDirectories(databasePath.getParent());
            }
            connection = DriverManager.getConnection("jdbc:sqlite:" + databasePath);
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
            }
            runScript("/db/schema.sql");
            runScript("/db/seed.sql");
        } catch (SQLException | IOException ex) {
            throw new IllegalStateException("Unable to initialize the HopeBridge database", ex);
        }
    }

    public static synchronized Database getInstance() {
        if (instance == null) {
            instance = new Database();
        }
        return instance;
    }

    public Connection getConnection() {
        return connection;
    }

    private void runScript(String resourceName) throws IOException, SQLException {
        String script = readResource(resourceName);
        for (String part : script.split(";")) {
            String sql = part.trim();
            if (!sql.isEmpty()) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute(sql);
                }
            }
        }
    }

    private String readResource(String resourceName) throws IOException {
        try (InputStream input = Database.class.getResourceAsStream(resourceName)) {
            if (input == null) {
                throw new FileNotFoundException("Missing resource " + resourceName);
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    public static synchronized void shutdown() {
        if (instance != null) {
            try {
                instance.connection.close();
            } catch (SQLException ignored) {
            } finally {
                instance = null;
            }
        }
    }
}
