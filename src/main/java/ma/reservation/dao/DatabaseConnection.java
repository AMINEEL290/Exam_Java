package ma.reservation.dao;

import ma.reservation.config.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConnection {
    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/ReservationDB";

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        try {
            String url = AppConfig.get("db.url", DEFAULT_URL);
            String user = AppConfig.require("db.user");
            String password = AppConfig.require("db.password");
            return DriverManager.getConnection(url, user, password);
        } catch (IllegalStateException ex) {
            throw new SQLException(ex.getMessage(), ex);
        }
    }
}
