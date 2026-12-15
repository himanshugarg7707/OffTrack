package offtrack.db;

import offtrack.model.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * JDBC persistence operations for incidents and ambulance dispatches.
 */
public final class DatabaseDispatchDao {

    private DatabaseDispatchDao() { }

    public static void saveDispatch(DispatchRecord record) {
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

    public static List<DispatchRecord> loadDispatches() {
        List<DispatchRecord> records = new ArrayList<>();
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

    public static int maxNumericSuffix(String table, String prefix) {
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

    public static void markCompleted(String dispatchId) {
        String sql = "UPDATE dispatch_records SET status = 'COMPLETED' WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dispatchId);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[JDBC] Failed to mark dispatch " + dispatchId + " completed: " + e.getMessage());
        }
    }
}
