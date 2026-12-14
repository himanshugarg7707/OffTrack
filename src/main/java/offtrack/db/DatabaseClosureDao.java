package offtrack.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * JDBC persistence operations for road closures.
 */
public final class DatabaseClosureDao {

    private DatabaseClosureDao() { }

    public static Map<String, String> loadClosures() {
        Map<String, String> closures = new LinkedHashMap<>();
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

    public static void saveClosure(String roadId, String reason) {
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

    public static void deleteClosure(String roadId) {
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
}
