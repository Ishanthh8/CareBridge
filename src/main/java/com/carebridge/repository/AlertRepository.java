package com.carebridge.repository;

import com.carebridge.config.DatabaseConnection;
import com.carebridge.model.Alert;
import com.carebridge.model.AlertSeverity;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AlertRepository {

    public void save(Alert alert) {
        String sql = "INSERT INTO alerts " +
                "(alert_id, patient_id, message, severity, resolved, created_at, resolved_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, alert.getAlertId());
            statement.setInt(2, alert.getPatientId());
            statement.setString(3, alert.getMessage());
            statement.setString(4, alert.getSeverity().name());
            statement.setBoolean(5, alert.isResolved());
            statement.setTimestamp(6, Timestamp.valueOf(alert.getCreatedAt()));

            if (alert.getResolvedAt() != null) {
                statement.setTimestamp(
                        7,
                        Timestamp.valueOf(alert.getResolvedAt())
                );
            } else {
                statement.setNull(7, Types.TIMESTAMP);
            }

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to save alert: " + e.getMessage(), e
            );
        }
    }

    public List<Alert> findByPatientId(int patientId) {
        String sql = "SELECT * FROM alerts WHERE patient_id = ? " +
                "ORDER BY created_at DESC";

        List<Alert> alerts = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, patientId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    alerts.add(mapAlert(resultSet));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to retrieve alerts: " + e.getMessage(), e
            );
        }

        return alerts;
    }

    public List<Alert> findUnresolvedByPatientId(int patientId) {
        String sql = "SELECT * FROM alerts " +
                "WHERE patient_id = ? AND resolved = FALSE " +
                "ORDER BY created_at DESC";

        List<Alert> alerts = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, patientId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    alerts.add(mapAlert(resultSet));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to retrieve unresolved alerts: "
                            + e.getMessage(), e
            );
        }

        return alerts;
    }

    public Alert findById(int alertId) {
        String sql = "SELECT * FROM alerts WHERE alert_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, alertId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapAlert(resultSet);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to retrieve alert: " + e.getMessage(), e
            );
        }

        return null;
    }

    public void resolve(int alertId, LocalDateTime resolvedAt) {
        String sql = "UPDATE alerts " +
                "SET resolved = TRUE, resolved_at = ? " +
                "WHERE alert_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setTimestamp(
                    1,
                    Timestamp.valueOf(resolvedAt)
            );
            statement.setInt(2, alertId);

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to resolve alert: " + e.getMessage(), e
            );
        }
    }

    public boolean existsById(int alertId) {
        String sql = "SELECT COUNT(*) FROM alerts WHERE alert_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, alertId);

            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1) > 0;
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to check alert: " + e.getMessage(), e
            );
        }
    }

    private Alert mapAlert(ResultSet resultSet)
            throws SQLException {

        Alert alert = new Alert(
                resultSet.getInt("alert_id"),
                resultSet.getInt("patient_id"),
                resultSet.getString("message"),
                AlertSeverity.valueOf(
                        resultSet.getString("severity")
                )
        );

        if (resultSet.getBoolean("resolved")) {
            alert.resolve();
        }

        return alert;
    }
}