package com.carebridge.repository;

import com.carebridge.config.DatabaseConnection;
import com.carebridge.model.AuditLog;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AuditLogRepository {

    public void save(AuditLog log) {
        String sql = "INSERT INTO audit_logs " +
                "(log_id, actor_id, actor_role, action, details, created_at) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, log.getLogId());
            statement.setInt(2, log.getActorId());
            statement.setString(3, log.getActorRole());
            statement.setString(4, log.getAction());
            statement.setString(5, log.getDetails());
            statement.setTimestamp(
                    6,
                    Timestamp.valueOf(log.getTimestamp())
            );

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to save audit log: " + e.getMessage(), e
            );
        }
    }

    public List<AuditLog> findAll() {
        String sql = "SELECT * FROM audit_logs ORDER BY created_at DESC";

        List<AuditLog> logs = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                logs.add(
                        new AuditLog(
                                resultSet.getInt("log_id"),
                                resultSet.getInt("actor_id"),
                                resultSet.getString("actor_role"),
                                resultSet.getString("action"),
                                resultSet.getString("details")
                        )
                );
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to retrieve audit logs: "
                            + e.getMessage(), e
            );
        }

        return logs;
    }

    public List<AuditLog> findByActor(int actorId) {
        String sql = "SELECT * FROM audit_logs " +
                "WHERE actor_id = ? ORDER BY created_at DESC";

        List<AuditLog> logs = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, actorId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    logs.add(
                            new AuditLog(
                                    resultSet.getInt("log_id"),
                                    resultSet.getInt("actor_id"),
                                    resultSet.getString("actor_role"),
                                    resultSet.getString("action"),
                                    resultSet.getString("details")
                            )
                    );
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to retrieve audit logs: "
                            + e.getMessage(), e
            );
        }

        return logs;
    }
}