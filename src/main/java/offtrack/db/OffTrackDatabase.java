package offtrack.db;

import offtrack.model.*;

import java.sql.*;
import java.util.*;

/**
 * JDBC persistence and schema bootstrapper for OffTrack (MySQL 8+).
 */
public final class OffTrackDatabase {
    private boolean connected;

    public boolean isConnected() {
        return connected;
    }

    public boolean initialize() {
        if (!DatabaseConfig.isConfigured()) {
            System.out.println("[JDBC] MySQL credentials not configured yet in DatabaseConfig.java (running in-memory mode).");
            connected = false;
            return false;
        }

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("[JDBC] MySQL JDBC Driver not found on classpath. Add lib/mysql-connector-j-8.4.0.jar.");
            connected = false;
            return false;
        }

        try (Connection serverConn = DatabaseConfig.getServerConnection();
             Statement stmt = serverConn.createStatement()) {
            stmt.executeUpdate(
                "CREATE DATABASE IF NOT EXISTS " + DatabaseConfig.DB_NAME
                + " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"
            );
        } catch (SQLException e) {
            System.err.println("[JDBC] Could not connect to MySQL server: " + e.getMessage());
            connected = false;
            return false;
        }

        try (Connection conn = DatabaseConfig.getConnection()) {
            DatabaseSeeder.createTables(conn);
            DatabaseSeeder.seedDefaultData(conn);
            connected = true;
            System.out.println("[JDBC] Connected to MySQL database '" + DatabaseConfig.DB_NAME + "' successfully.");
            return true;
        } catch (SQLException e) {
            System.err.println("[JDBC] Schema initialization failed: " + e.getMessage());
            connected = false;
            return false;
        }
    }

    public Map<String, String> authenticateUser(String email, String password) throws SQLException {
        return DatabaseAuthDao.authenticateUser(email, password);
    }

    public Map<String, String> loadClosures() {
        if (!connected) return new LinkedHashMap<>();
        return DatabaseClosureDao.loadClosures();
    }

    public void saveClosure(String roadId, String reason) {
        if (!connected) return;
        DatabaseClosureDao.saveClosure(roadId, reason);
    }

    public void deleteClosure(String roadId) {
        if (!connected) return;
        DatabaseClosureDao.deleteClosure(roadId);
    }

    public void saveDispatch(DispatchRecord record) {
        if (!connected) return;
        DatabaseDispatchDao.saveDispatch(record);
    }

    public List<DispatchRecord> loadDispatches() {
        if (!connected) return new ArrayList<>();
        return DatabaseDispatchDao.loadDispatches();
    }

    public int nextDispatchSequence() {
        if (!connected) return 1;
        return DatabaseDispatchDao.maxNumericSuffix("dispatch_records", "DSP-") + 1;
    }

    public int nextIncidentSequence() {
        if (!connected) return 1;
        return DatabaseDispatchDao.maxNumericSuffix("incidents", "INC-") + 1;
    }

    public void markDispatchCompleted(String dispatchId) {
        if (!connected) return;
        DatabaseDispatchDao.markCompleted(dispatchId);
    }
}
