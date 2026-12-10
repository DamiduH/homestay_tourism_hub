package lk.homestay.db;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Reads db.properties (db.url, db.user, db.password) from the working folder or classpath. */
public class DBConnection {
    private static Properties props;

    private static synchronized Properties load() throws SQLException {
        if (props != null) return props;
        Properties p = new Properties();
        try (InputStream in = new FileInputStream("db.properties")) {
            p.load(in);
        } catch (IOException fileMissing) {
            try (InputStream in = DBConnection.class.getResourceAsStream("/db.properties")) {
                if (in == null) throw new SQLException("db.properties not found. Copy db.properties.example to db.properties.");
                p.load(in);
            } catch (IOException e) {
                throw new SQLException("Could not read db.properties", e);
            }
        }
        props = p;
        return p;
    }

    /** New connection each call; caller closes it. */
    public static Connection getConnection() throws SQLException {
        Properties p = load();
        return DriverManager.getConnection(p.getProperty("db.url"), p.getProperty("db.user"), p.getProperty("db.password"));
    }

    public static boolean testConnection() {
        try (Connection c = getConnection()) {
            return c.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }
}
