package gharsa.repository;

import gharsa.config.Database;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AnalysisRepository {

    public record AlertRecord(long id, long plotId, String sensorType, String level, String message,
                              String recommendation, double value, String status,
                              String openedAt, String closedAt) {}

    public record Latest(String sensorType, String unit, double value, String measuredAt) {}

    private static final String ALERT_COLS =
            "id, plot_id, sensor_type, level, message, recommendation, value, status, opened_at, closed_at";

    private AlertRecord map(ResultSet rs) throws SQLException {
        return new AlertRecord(rs.getLong("id"), rs.getLong("plot_id"), rs.getString("sensor_type"),
                rs.getString("level"), rs.getString("message"), rs.getString("recommendation"),
                rs.getDouble("value"), rs.getString("status"),
                rs.getString("opened_at"), rs.getString("closed_at"));
    }

    /** Dernière mesure de chaque capteur d'une parcelle. */
    public List<Latest> latestReadings(long plotId) {
        String sql = "SELECT s.sensor_type, s.unit, r.value, r.measured_at "
                + "FROM sensors s JOIN sensor_readings r ON r.sensor_id = s.id "
                + "WHERE s.plot_id = ? AND r.id = (SELECT MAX(id) FROM sensor_readings WHERE sensor_id = s.id) "
                + "ORDER BY s.id";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, plotId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Latest> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new Latest(rs.getString("sensor_type"), rs.getString("unit"),
                            rs.getDouble("value"), rs.getString("measured_at")));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lecture des dernières mesures", e);
        }
    }

    public Optional<AlertRecord> findOpen(long plotId, String sensorType) {
        String sql = "SELECT " + ALERT_COLS + " FROM alerts WHERE plot_id = ? AND sensor_type = ? AND status = 'OPEN'";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, plotId);
            ps.setString(2, sensorType);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lecture de l'alerte", e);
        }
    }

    public AlertRecord open(long plotId, String sensorType, String level, String message,
                            String recommendation, double value, String openedAt) {
        String sql = "INSERT INTO alerts (plot_id, sensor_type, level, message, recommendation, value, status, opened_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, 'OPEN', ?)";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, plotId);
            ps.setString(2, sensorType);
            ps.setString(3, level);
            ps.setString(4, message);
            ps.setString(5, recommendation);
            ps.setDouble(6, value);
            ps.setString(7, openedAt);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new AlertRecord(keys.getLong(1), plotId, sensorType, level, message,
                        recommendation, value, "OPEN", openedAt, null);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur création de l'alerte", e);
        }
    }

    public void close(long alertId, String closedAt) {
        String sql = "UPDATE alerts SET status = 'CLOSED', closed_at = ? WHERE id = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, closedAt);
            ps.setLong(2, alertId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur fermeture de l'alerte", e);
        }
    }

    /** status = null : toutes les alertes de la parcelle. */
    public List<AlertRecord> list(long plotId, String status) {
        String sql = "SELECT " + ALERT_COLS + " FROM alerts WHERE plot_id = ?"
                + (status != null ? " AND status = ?" : "") + " ORDER BY id DESC";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, plotId);
            if (status != null) ps.setString(2, status);
            try (ResultSet rs = ps.executeQuery()) {
                List<AlertRecord> list = new ArrayList<>();
                while (rs.next()) list.add(map(rs));
                return list;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lecture des alertes", e);
        }
    }
}