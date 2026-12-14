package offtrack.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * JDBC connection settings for MySQL.
 * Fill in DB_USER and DB_PASSWORD (or set OFFTRACK_DB_USER / OFFTRACK_DB_PASSWORD env vars).
 */
public final class DatabaseConfig {
    public static final String DB_HOST = "localhost";
    public static final String DB_PORT = "3306";
    public static final String DB_NAME = "offtrack_db";

    // =========================================================================
    // FILL YOUR MYSQL USERNAME AND PASSWORD BELOW
    // =========================================================================
    public static final String DB_USER = "root";
    public static final String DB_PASSWORD = "Himindian@123";
    // =========================================================================

    private static final String PARAMS = "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";

    private DatabaseConfig() { }

    public static String getUrl() {
        String env = System.getenv("OFFTRACK_DB_URL");
        if (env != null && !env.trim().isEmpty()) {
            return env.trim();
        }
        return "jdbc:mysql://" + DB_HOST + ":" + DB_PORT + "/" + DB_NAME + PARAMS;
    }

    public static String getServerUrl() {
        return "jdbc:mysql://" + DB_HOST + ":" + DB_PORT + "/" + PARAMS;
    }

    public static String getUser() {
        String env = System.getenv("OFFTRACK_DB_USER");
        return (env != null && !env.trim().isEmpty()) ? env.trim() : DB_USER;
    }

    public static String getPassword() {
        String env = System.getenv("OFFTRACK_DB_PASSWORD");
        return (env != null) ? env : DB_PASSWORD;
    }

    public static boolean isConfigured() {
        String user = getUser();
        String pass = getPassword();
        return user != null && !user.trim().isEmpty()
                && !"YOUR_MYSQL_USERNAME".equals(user)
                && pass != null
                && !"YOUR_MYSQL_PASSWORD".equals(pass);
    }

    public static Connection getServerConnection() throws SQLException {
        return DriverManager.getConnection(getServerUrl(), getUser(), getPassword());
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(getUrl(), getUser(), getPassword());
    }
}
