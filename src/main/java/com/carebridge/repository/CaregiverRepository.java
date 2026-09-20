package com.carebridge.repository;

import com.carebridge.config.DatabaseConnection;
import com.carebridge.model.Caregiver;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CaregiverRepository {

    public void save(Caregiver caregiver) {
        String sql = "INSERT INTO caregivers " +
                "(caregiver_id, name, email, phone_number) " +
                "VALUES (?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, caregiver.getId());
            statement.setString(2, caregiver.getName());
            statement.setString(3, caregiver.getEmail());
            statement.setString(4, caregiver.getPhoneNumber());

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to save caregiver: "
                            + e.getMessage(), e
            );
        }
    }

    public Caregiver findById(int caregiverId) {
        String sql = "SELECT * FROM caregivers WHERE caregiver_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, caregiverId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    return new Caregiver(
                            resultSet.getInt("caregiver_id"),
                            resultSet.getString("name"),
                            resultSet.getString("email"),
                            resultSet.getString("phone_number")
                    );
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to retrieve caregiver: "
                            + e.getMessage(), e
            );
        }

        return null;
    }

    public List<Caregiver> findAll() {
        String sql = "SELECT * FROM caregivers ORDER BY caregiver_id";

        List<Caregiver> caregivers = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {

                caregivers.add(
                        new Caregiver(
                                resultSet.getInt("caregiver_id"),
                                resultSet.getString("name"),
                                resultSet.getString("email"),
                                resultSet.getString("phone_number")
                        )
                );
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to retrieve caregivers: "
                            + e.getMessage(), e
            );
        }

        return caregivers;
    }

    public boolean existsById(int caregiverId) {
        return findById(caregiverId) != null;
    }
}