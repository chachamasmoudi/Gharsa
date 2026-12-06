package gharsa.repository;

import gharsa.config.Database;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AnalysisRepository {

    public record AlertRecord(long id, long plotId, String sensorType, String level, String message,
                              String recommendation, double value, String status,
                              String openedAt, String closedAt, String updatedAt) {}

    public record Latest(String sensorType, String unit, double value, String measuredAt) {}

    public record ConditionState(long plotId, String sensorType, String activeLevel,
                                 String handledLevel, double lastValue, String lastMeasuredAt) {}

    public record AlertSummary(long openCount, long closedCount, long criticalOpenCount) {}

    public record AlertPage(List<AlertRecord> items, int page, int size, long totalItems, int totalPages,
                            long openCount, long closedCount, long criticalOpenCount) {}

    private static final String ALERT_COLS =
            "id, plot_id, sensor_type, level, message, recommendation, value, status, opened_at, closed_at, "
                    + "COALESCE(updated_at, opened_at) AS updated_at";

    private AlertRecord map(ResultSet rs) throws SQLException {
        return new AlertRecord(rs.getLong("id"), rs.getLong("plot_id"), rs.getString("sensor_type"),
                rs.getString("level"), rs.getString("message"), rs.getString("recommendation"),
                rs.getDouble("value"), rs.getString("status"),
                rs.getString("opened_at"), rs.getString("closed_at"), rs.getString("updated_at"));
    }

    /** Dernière mesure de chaque capteur actif d'une parcelle. */
    public List<Latest> latestReadings(long plotId) {
        String sql = "SELECT s.sensor_type, s.unit, r.value, r.measured_at "
                + "FROM sensors s JOIN sensor_readings r ON r.sensor_id = s.id "
                + "WHERE s.plot_id = ? AND s.active = 1 "
                + "AND r.id = (SELECT MAX(id) FROM sensor_readings WHERE sensor_id = s.id) "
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

    public int countActiveSensors(long plotId) {
        String sql = "SELECT COUNT(*) FROM sensors WHERE plot_id = ? AND active = 1";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, plotId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur comptage des capteurs", e);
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
        String sql = "INSERT INTO alerts (plot_id, sensor_type, level, message, recommendation, value, status, opened_at, updated_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, 'OPEN', ?, ?)";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, plotId);
            ps.setString(2, sensorType);
            ps.setString(3, level);
            ps.setString(4, message);
            ps.setString(5, recommendation);
            ps.setDouble(6, value);
            ps.setString(7, openedAt);
            ps.setString(8, openedAt);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new AlertRecord(keys.getLong(1), plotId, sensorType, level, message,
                        recommendation, value, "OPEN", openedAt, null, openedAt);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur création de l'alerte", e);
        }
    }

    public void updateOpen(long alertId, String level, String message, String recommendation,
                           double value, String updatedAt) {
        String sql = "UPDATE alerts SET level = ?, message = ?, recommendation = ?, value = ?, updated_at = ? "
                + "WHERE id = ? AND status = 'OPEN'";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, level);
            ps.setString(2, message);
            ps.setString(3, recommendation);
            ps.setDouble(4, value);
            ps.setString(5, updatedAt);
            ps.setLong(6, alertId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur mise à jour de l'alerte", e);
        }
    }

    public Optional<AlertRecord> findById(long alertId) {
        String sql = "SELECT " + ALERT_COLS + " FROM alerts WHERE id = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, alertId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lecture de l'alerte", e);
        }
    }

    public void close(long alertId, String closedAt) {
        String sql = "UPDATE alerts SET status = 'CLOSED', closed_at = ?, updated_at = ? WHERE id = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, closedAt);
            ps.setString(2, closedAt);
            ps.setLong(3, alertId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur fermeture de l'alerte", e);
        }
    }

    public void reopen(long alertId, String updatedAt) {
        String sql = "UPDATE alerts SET status = 'OPEN', closed_at = NULL, updated_at = ? WHERE id = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, updatedAt);
            ps.setLong(2, alertId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur réouverture de l'alerte", e);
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

    public AlertSummary summarize(long plotId) {
        String sql = "SELECT "
                + "COALESCE(SUM(CASE WHEN status = 'OPEN' THEN 1 ELSE 0 END), 0) AS open_cnt, "
                + "COALESCE(SUM(CASE WHEN status = 'CLOSED' THEN 1 ELSE 0 END), 0) AS closed_cnt, "
                + "COALESCE(SUM(CASE WHEN status = 'OPEN' AND level = 'CRITICAL' THEN 1 ELSE 0 END), 0) AS crit_open_cnt "
                + "FROM alerts WHERE plot_id = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, plotId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new AlertSummary(rs.getLong("open_cnt"), rs.getLong("closed_cnt"), rs.getLong("crit_open_cnt"));
                }
                return new AlertSummary(0, 0, 0);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur résumé des alertes", e);
        }
    }

    public AlertPage listFiltered(long plotId, String status, String level, String sensorType,
                                  String from, String to, int page, int size) {
        StringBuilder where = new StringBuilder("WHERE plot_id = ?");
        List<Object> params = new ArrayList<>();
        params.add(plotId);

        if (status != null && !status.equals("ALL")) {
            where.append(" AND status = ?");
            params.add(status);
        }
        if (level != null && !level.equals("ALL")) {
            where.append(" AND level = ?");
            params.add(level);
        }
        if (sensorType != null && !sensorType.equals("ALL")) {
            where.append(" AND sensor_type = ?");
            params.add(sensorType);
        }
        if (from != null && !from.isBlank()) {
            where.append(" AND opened_at >= ?");
            params.add(from);
        }
        if (to != null && !to.isBlank()) {
            where.append(" AND opened_at <= ?");
            params.add(to);
        }

        String orderClause = "OPEN".equals(status)
                ? " ORDER BY CASE level WHEN 'CRITICAL' THEN 0 WHEN 'WARNING' THEN 1 ELSE 2 END, COALESCE(updated_at, opened_at) DESC, id DESC"
                : " ORDER BY COALESCE(closed_at, opened_at) DESC, id DESC";

        String countSql = "SELECT COUNT(*) FROM alerts " + where;
        String pageSql = "SELECT " + ALERT_COLS + " FROM alerts " + where + orderClause + " LIMIT ? OFFSET ?";

        try (Connection c = Database.getConnection()) {
            long totalItems;
            try (PreparedStatement countPs = c.prepareStatement(countSql)) {
                bindParams(countPs, params);
                try (ResultSet rs = countPs.executeQuery()) {
                    totalItems = rs.next() ? rs.getLong(1) : 0L;
                }
            }

            int totalPages = totalItems == 0 ? 1 : (int) Math.ceil((double) totalItems / size);
            int safePage = Math.min(Math.max(page, 1), totalPages);
            int offset = (safePage - 1) * size;

            List<AlertRecord> items = new ArrayList<>();
            try (PreparedStatement pagePs = c.prepareStatement(pageSql)) {
                int idx = bindParams(pagePs, params);
                pagePs.setInt(idx++, size);
                pagePs.setInt(idx, offset);
                try (ResultSet rs = pagePs.executeQuery()) {
                    while (rs.next()) items.add(map(rs));
                }
            }

            AlertSummary summary = summarize(plotId);
            return new AlertPage(items, safePage, size, totalItems, totalPages,
                    summary.openCount(), summary.closedCount(), summary.criticalOpenCount());
        } catch (SQLException e) {
            throw new RuntimeException("Erreur pagination des alertes", e);
        }
    }

    private int bindParams(PreparedStatement ps, List<Object> params) throws SQLException {
        int i = 1;
        for (Object param : params) {
            ps.setObject(i++, param);
        }
        return i;
    }

    public Optional<ConditionState> findConditionState(long plotId, String sensorType) {
        String sql = "SELECT plot_id, sensor_type, active_level, handled_level, last_value, last_measured_at "
                + "FROM sensor_condition_states WHERE plot_id = ? AND sensor_type = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, plotId);
            ps.setString(2, sensorType);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(new ConditionState(
                        rs.getLong("plot_id"),
                        rs.getString("sensor_type"),
                        rs.getString("active_level"),
                        rs.getString("handled_level"),
                        rs.getDouble("last_value"),
                        rs.getString("last_measured_at")));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lecture de l'état de condition", e);
        }
    }

    public void upsertConditionState(long plotId, String sensorType, String activeLevel,
                                     String handledLevel, double lastValue, String lastMeasuredAt) {
        String sql = "INSERT INTO sensor_condition_states "
                + "(plot_id, sensor_type, active_level, handled_level, last_value, last_measured_at) "
                + "VALUES (?, ?, ?, ?, ?, ?) "
                + "ON CONFLICT(plot_id, sensor_type) DO UPDATE SET "
                + "active_level = excluded.active_level, "
                + "handled_level = excluded.handled_level, "
                + "last_value = excluded.last_value, "
                + "last_measured_at = excluded.last_measured_at";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, plotId);
            ps.setString(2, sensorType);
            ps.setString(3, activeLevel);
            if (handledLevel == null) ps.setNull(4, Types.VARCHAR);
            else ps.setString(4, handledLevel);
            ps.setDouble(5, lastValue);
            ps.setString(6, lastMeasuredAt);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur mise à jour de l'état de condition", e);
        }
    }
}
