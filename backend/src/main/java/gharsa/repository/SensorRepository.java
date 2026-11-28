package gharsa.repository;

import gharsa.config.Database;
import gharsa.model.Reading;
import gharsa.model.Sensor;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SensorRepository {

    public List<Sensor> findByPlot(long plotId) {
        String sql = "SELECT id, plot_id, sensor_type, unit, active FROM sensors WHERE plot_id = ? ORDER BY id";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, plotId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Sensor> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new Sensor(rs.getLong("id"), rs.getLong("plot_id"),
                            rs.getString("sensor_type"), rs.getString("unit"), rs.getInt("active") == 1));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lecture des capteurs", e);
        }
    }

    public Optional<Sensor> findByPlotAndType(long plotId, String sensorType) {
        String sql = "SELECT id, plot_id, sensor_type, unit, active FROM sensors WHERE plot_id = ? AND sensor_type = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, plotId);
            ps.setString(2, sensorType);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Sensor(rs.getLong("id"), rs.getLong("plot_id"),
                            rs.getString("sensor_type"), rs.getString("unit"), rs.getInt("active") == 1));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lecture du capteur", e);
        }
    }

    public void insertReading(long sensorId, double value, String measuredAt) {
        String sql = "INSERT INTO sensor_readings (sensor_id, value, measured_at) VALUES (?, ?, ?)";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, sensorId);
            ps.setDouble(2, value);
            ps.setString(3, measuredAt);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur enregistrement de la mesure", e);
        }
    }

    public List<Reading> findReadings(long plotId, String sensorType, int limit) {
        String sql = "SELECT r.id, s.sensor_type, r.value, s.unit, r.measured_at "
                + "FROM sensor_readings r JOIN sensors s ON s.id = r.sensor_id "
                + "WHERE s.plot_id = ? " + (sensorType != null ? "AND s.sensor_type = ? " : "")
                + "ORDER BY r.measured_at DESC, r.id DESC LIMIT ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            int i = 1;
            ps.setLong(i++, plotId);
            if (sensorType != null) ps.setString(i++, sensorType);
            ps.setInt(i, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<Reading> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new Reading(rs.getLong("id"), rs.getString("sensor_type"),
                            rs.getDouble("value"), rs.getString("unit"), rs.getString("measured_at")));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lecture des mesures", e);
        }
    }
}