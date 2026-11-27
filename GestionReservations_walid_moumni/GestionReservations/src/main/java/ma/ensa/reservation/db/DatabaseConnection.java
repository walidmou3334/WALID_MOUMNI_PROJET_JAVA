package ma.ensa.reservation.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String URL = System.getenv().getOrDefault("RESERVATION_DB_URL", "jdbc:mysql://localhost:3309/reservationdb");

    private static final String USER = System.getenv().getOrDefault("RESERVATION_DB_USER", "root");

    public static Connection getConnection() throws SQLException {
        String password = System.getenv("RESERVATION_DB_PASSWORD");

        if (password == null) {
            password = "";
        }

        return DriverManager.getConnection(URL, USER, password);
    }
}