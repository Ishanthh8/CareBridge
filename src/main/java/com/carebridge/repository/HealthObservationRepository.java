package com.carebridge.repository;

import com.carebridge.config.DatabaseConnection;
import com.carebridge.model.HealthObservation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class HealthObservationRepository {

    public void save(HealthObservation observation) {

        String sql =
                "INSERT INTO health_observations " +
                        "(observation_id, patient_id, type, value, unit, notes, recorded_at) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection =
                     DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, observation.getObservationId());
            statement.setInt(2, observation.getPatientId());
            statement.setString(3, observation.getType());
            statement.setDouble(4, observation.getValue());
            statement.setString(5, observation.getUnit());
            statement.setString(6, observation.getNotes());
            statement.setTimestamp(
                    7,
                    Timestamp.valueOf(observation.getRecordedAt())
            );

            statement.executeUpdate();

        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to save health observation.",
                    e
            );
        }
    }

    public List<HealthObservation> findByPatientId(
            int patientId) {

        List<HealthObservation> observations =
                new ArrayList<>();

        String sql =
                "SELECT observation_id, patient_id, type, " +
                        "value, unit, notes, recorded_at " +
                        "FROM health_observations " +
                        "WHERE patient_id = ? " +
                        "ORDER BY recorded_at";

        try (Connection connection =
                     DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, patientId);

            ResultSet resultSet =
                    statement.executeQuery();

            while (resultSet.next()) {

                HealthObservation observation =
                        new HealthObservation(
                                resultSet.getInt("observation_id"),
                                resultSet.getInt("patient_id"),
                                resultSet.getString("type"),
                                resultSet.getDouble("value"),
                                resultSet.getString("unit"),
                                resultSet.getString("notes"),
                                resultSet.getTimestamp("recorded_at")
                                        .toLocalDateTime()
                        );

                observations.add(observation);
            }

        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to retrieve health observations.",
                    e
            );
        }

        return observations;
    }

    public HealthObservation findById(
            int observationId) {

        String sql =
                "SELECT observation_id, patient_id, type, " +
                        "value, unit, notes, recorded_at " +
                        "FROM health_observations " +
                        "WHERE observation_id = ?";

        try (Connection connection =
                     DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, observationId);

            ResultSet resultSet =
                    statement.executeQuery();

            if (resultSet.next()) {

                return new HealthObservation(
                        resultSet.getInt("observation_id"),
                        resultSet.getInt("patient_id"),
                        resultSet.getString("type"),
                        resultSet.getDouble("value"),
                        resultSet.getString("unit"),
                        resultSet.getString("notes"),
                        resultSet.getTimestamp("recorded_at")
                                .toLocalDateTime()
                );
            }

        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to retrieve health observation.",
                    e
            );
        }

        return null;
    }

    public boolean existsById(int observationId) {

        String sql =
                "SELECT COUNT(*) FROM health_observations " +
                        "WHERE observation_id = ?";

        try (Connection connection =
                     DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, observationId);

            ResultSet resultSet =
                    statement.executeQuery();

            if (resultSet.next()) {
                return resultSet.getInt(1) > 0;
            }

        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to check health observation.",
                    e
            );
        }

        return false;
    }

    public void deleteById(int observationId) {

        String sql =
                "DELETE FROM health_observations " +
                        "WHERE observation_id = ?";

        try (Connection connection =
                     DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, observationId);
            statement.executeUpdate();

        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to delete health observation.",
                    e
            );
        }
    }
}