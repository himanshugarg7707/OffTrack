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
        Map<String, String> closures = new LinkedHashMap<>();
        if (!connected) return closures;
        String sql = "SELECT road_id, reason FROM road_closures ORDER BY reported_at ASC";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                closures.put(rs.getString("road_id"), rs.getString("reason"));
            }
        } catch (SQLException e) {
            System.err.println("[JDBC] Failed to load road closures: " + e.getMessage());
        }
        return closures;
    }

    public void saveClosure(String roadId, String reason) {
        if (!connected) return;
        String upsert = "INSERT INTO road_closures (road_id, reason) VALUES (?, ?) "
                + "ON DUPLICATE KEY UPDATE reason = VALUES(reason), reported_at = CURRENT_TIMESTAMP";
        String updateRoad = "UPDATE roads SET is_blocked = TRUE WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps1 = conn.prepareStatement(upsert);
                 PreparedStatement ps2 = conn.prepareStatement(updateRoad)) {
                ps1.setString(1, roadId);
                ps1.setString(2, reason);
                ps1.executeUpdate();

                ps2.setString(1, roadId);
                ps2.executeUpdate();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("[JDBC] Failed to save closure for " + roadId + ": " + e.getMessage());
        }
    }

    public void deleteClosure(String roadId) {
        if (!connected) return;
        String del = "DELETE FROM road_closures WHERE road_id = ?";
        String updateRoad = "UPDATE roads SET is_blocked = FALSE WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps1 = conn.prepareStatement(del);
                 PreparedStatement ps2 = conn.prepareStatement(updateRoad)) {
                ps1.setString(1, roadId);
                ps1.executeUpdate();

                ps2.setString(1, roadId);
                ps2.executeUpdate();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("[JDBC] Failed to delete closure for " + roadId + ": " + e.getMessage());
        }
    }

    public void saveDispatch(DispatchRecord record) {
        if (!connected) return;
        String insertIncident = "INSERT IGNORE INTO incidents (id, location_id, description, priority) VALUES (?, ?, ?, ?)";
        String insertDispatch = "INSERT IGNORE INTO dispatch_records "
                + "(id, incident_id, vehicle_id, vehicle_type, route_path, eta_minutes, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psInc = conn.prepareStatement(insertIncident);
                 PreparedStatement psDisp = conn.prepareStatement(insertDispatch)) {
                Incident inc = record.getIncident();
                psInc.setString(1, inc.getId());
                psInc.setString(2, inc.getLocationId());
                psInc.setString(3, inc.getDescription());
                psInc.setString(4, inc.getPriority().name());
                psInc.executeUpdate();

                psDisp.setString(1, record.getId());
                psDisp.setString(2, inc.getId());
                psDisp.setString(3, record.getVehicle().getVehicleId());
                psDisp.setString(4, record.getVehicle().getVehicleType());
                psDisp.setString(5, String.join(",", record.getRoute().getLocationIds()));
                psDisp.setInt(6, record.getEta().getEstimatedMinutes());
                psDisp.setString(7, record.getStatus().name());
                psDisp.executeUpdate();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("[JDBC] Failed to save dispatch " + record.getId() + ": " + e.getMessage());
        }
    }

    public List<DispatchRecord> loadDispatches() {
        List<DispatchRecord> records = new ArrayList<>();
        if (!connected) return records;
        String sql = "SELECT d.id AS dispatch_id, d.vehicle_id, d.route_path, d.eta_minutes, d.status, "
                + "i.id AS incident_id, i.location_id, i.description, i.priority "
                + "FROM dispatch_records d "
                + "JOIN incidents i ON d.incident_id = i.id "
                + "ORDER BY d.dispatched_at ASC";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Priority priority;
                try {
                    priority = Priority.valueOf(rs.getString("priority"));
                } catch (IllegalArgumentException e) {
                    priority = Priority.CRITICAL;
                }
                Incident incident = new Incident(
                    rs.getString("incident_id"),
                    rs.getString("location_id"),
                    rs.getString("description"),
                    priority
                );
                String pathStr = rs.getString("route_path");
                List<String> path = (pathStr == null || pathStr.trim().isEmpty())
                        ? Collections.emptyList()
                        : Arrays.asList(pathStr.split(","));
                DispatchRecord record = new DispatchRecord(
                    rs.getString("dispatch_id"),
                    incident,
                    new Ambulance(rs.getString("vehicle_id")),
                    new Route(path),
                    new TravelTime(rs.getInt("eta_minutes"))
                );
                if ("COMPLETED".equalsIgnoreCase(rs.getString("status"))) {
                    record.complete();
                }
                records.add(record);
            }
        } catch (SQLException e) {
            System.err.println("[JDBC] Failed to load dispatches: " + e.getMessage());
        }
        return records;
    }

    public int nextDispatchSequence() {
        return maxNumericSuffix("dispatch_records", "DSP-") + 1;
    }

    public int nextIncidentSequence() {
        return maxNumericSuffix("incidents", "INC-") + 1;
    }

    private int maxNumericSuffix(String table, String prefix) {
        if (!connected) return 0;
        String sql = "SELECT id FROM " + table;
        int max = 0;
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String id = rs.getString("id");
                if (id != null && id.startsWith(prefix)) {
                    try {
                        int val = Integer.parseInt(id.substring(prefix.length()));
                        if (val > max) max = val;
                    } catch (NumberFormatException ignored) { }
                }
            }
        } catch (SQLException ignored) { }
        return max;
    }
}
