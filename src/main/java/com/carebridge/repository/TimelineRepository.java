package com.carebridge.repository;

import com.carebridge.config.DatabaseConnection;
import com.carebridge.model.TimelineEvent;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TimelineRepository {

    public void save(TimelineEvent event) {
        String sql = "INSERT INTO timeline_events " +
                "(event_id, patient_id, event_type, description, created_at) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, event.getEventId());
            statement.setInt(2, event.getPatientId());
            statement.setString(3, event.getEventType());
            statement.setString(4, event.getDescription());
            statement.setTimestamp(
                    5,
                    Timestamp.valueOf(event.getCreatedAt())
            );

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to save timeline event: "
                            + e.getMessage(), e
            );
        }
    }

    public List<TimelineEvent> findByPatientId(int patientId) {
        String sql = "SELECT * FROM timeline_events " +
                "WHERE patient_id = ? ORDER BY created_at DESC";

        List<TimelineEvent> events = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, patientId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {

                    events.add(
                            new TimelineEvent(
                                    resultSet.getInt("event_id"),
                                    resultSet.getInt("patient_id"),
                                    resultSet.getString("event_type"),
                                    resultSet.getString("description")
                            )
                    );
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to retrieve timeline: "
                            + e.getMessage(), e
            );
        }

        return events;
    }
}