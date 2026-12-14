package offtrack.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * JDBC user authentication queries for OffTrack.
 */
public final class DatabaseAuthDao {

    private DatabaseAuthDao() { }

    public static Map<String, String> authenticateUser(String email, String password) throws SQLException {
        String sql = "SELECT email, full_name, role FROM users WHERE LOWER(email) = LOWER(?) AND password = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Map<String, String> user = new LinkedHashMap<>();
                    user.put("email", rs.getString("email"));
                    user.put("fullName", rs.getString("full_name"));
                    user.put("role", rs.getString("role"));
                    return user;
                }
            }
        }
        return null;
    }
}
