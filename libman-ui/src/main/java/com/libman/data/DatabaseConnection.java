package com.libman.data;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Properties;

public final class DatabaseConnection {

    private static final String PROPERTIES_FILE = "/db.properties";
    private static final DatabaseConnection INSTANCE = new DatabaseConnection();

    private final String url;
    private final String user;
    private final String password;

    private DatabaseConnection() {
        try (InputStream input = DatabaseConnection.class.getResourceAsStream(PROPERTIES_FILE)) {
            if (input == null) {
                throw new IllegalStateException("Database configuration file " + PROPERTIES_FILE + " not found on classpath.");
            }
            Properties properties = new Properties();
            properties.load(input);
            url = Objects.requireNonNull(properties.getProperty("db.url"), "db.url property is required");
            user = properties.getProperty("db.user", "");
            password = properties.getProperty("db.password", "");
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load database properties", ex);
        }
    }

    public static DatabaseConnection getInstance() {
        return INSTANCE;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }
}


