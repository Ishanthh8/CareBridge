package com.carebridge.repository;

import com.carebridge.config.DatabaseConnection;
import com.carebridge.model.Caregiver;
import com.carebridge.model.Patient;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PatientRepository {

    public void save(Patient patient) {

        String sql =
                "INSERT INTO patients " +
                        "(patient_id, name, email, phone_number, date_of_birth, emergency_contact, caregiver_id) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    patient.getId()
            );

            statement.setString(
                    2,
                    patient.getName()
            );

            statement.setString(
                    3,
                    patient.getEmail()
            );

            statement.setString(
                    4,
                    patient.getPhoneNumber()
            );

            statement.setDate(
                    5,
                    java.sql.Date.valueOf(
                            convertToSqlDate(
                                    patient.getDateOfBirth()
                            )
                    )
            );

            statement.setString(
                    6,
                    patient.getEmergencyContact()
            );

            if (patient.getCaregiver() != null) {

                statement.setInt(
                        7,
                        patient.getCaregiver().getId()
                );

            } else {

                statement.setNull(
                        7,
                        java.sql.Types.INTEGER
                );
            }

            statement.executeUpdate();

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to save patient: "
                            + e.getMessage(),
                    e
            );
        }
    }

    public List<Patient> findAll() {

        List<Patient> patients =
                new ArrayList<>();

        String sql =
                "SELECT p.patient_id, " +
                        "p.name, " +
                        "p.email, " +
                        "p.phone_number, " +
                        "p.date_of_birth, " +
                        "p.emergency_contact, " +
                        "c.caregiver_id, " +
                        "c.name AS caregiver_name, " +
                        "c.email AS caregiver_email, " +
                        "c.phone_number AS caregiver_phone " +
                        "FROM patients p " +
                        "LEFT JOIN caregivers c " +
                        "ON p.caregiver_id = c.caregiver_id " +
                        "ORDER BY p.patient_id";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet resultSet =
                        statement.executeQuery()
        ) {

            while (resultSet.next()) {

                patients.add(
                        mapPatient(resultSet)
                );
            }

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to retrieve patients: "
                            + e.getMessage(),
                    e
            );
        }

        return patients;
    }

    public Patient findById(int id) {

        String sql =
                "SELECT p.patient_id, " +
                        "p.name, " +
                        "p.email, " +
                        "p.phone_number, " +
                        "p.date_of_birth, " +
                        "p.emergency_contact, " +
                        "c.caregiver_id, " +
                        "c.name AS caregiver_name, " +
                        "c.email AS caregiver_email, " +
                        "c.phone_number AS caregiver_phone " +
                        "FROM patients p " +
                        "LEFT JOIN caregivers c " +
                        "ON p.caregiver_id = c.caregiver_id " +
                        "WHERE p.patient_id = ?";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    id
            );

            try (
                    ResultSet resultSet =
                            statement.executeQuery()
            ) {

                if (resultSet.next()) {

                    return mapPatient(
                            resultSet
                    );
                }
            }

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to find patient: "
                            + e.getMessage(),
                    e
            );
        }

        return null;
    }

    public void assignCaregiver(
            int patientId,
            Caregiver caregiver
    ) {

        saveCaregiver(caregiver);

        String sql =
                "UPDATE patients " +
                        "SET caregiver_id = ? " +
                        "WHERE patient_id = ?";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    caregiver.getId()
            );

            statement.setInt(
                    2,
                    patientId
            );

            int rows =
                    statement.executeUpdate();

            if (rows == 0) {

                throw new RuntimeException(
                        "Patient not found with ID: "
                                + patientId
                );
            }

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to assign caregiver: "
                            + e.getMessage(),
                    e
            );
        }
    }

    public void unassignCaregiver(
            int patientId
    ) {

        String sql =
                "UPDATE patients " +
                        "SET caregiver_id = NULL " +
                        "WHERE patient_id = ?";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    patientId
            );

            int rows =
                    statement.executeUpdate();

            if (rows == 0) {

                throw new RuntimeException(
                        "Patient not found with ID: "
                                + patientId
                );
            }

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to unassign caregiver: "
                            + e.getMessage(),
                    e
            );
        }
    }

    public Caregiver getAssignedCaregiver(
            int patientId
    ) {

        String sql =
                "SELECT c.caregiver_id, " +
                        "c.name, " +
                        "c.email, " +
                        "c.phone_number " +
                        "FROM patients p " +
                        "JOIN caregivers c " +
                        "ON p.caregiver_id = c.caregiver_id " +
                        "WHERE p.patient_id = ?";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    patientId
            );

            try (
                    ResultSet resultSet =
                            statement.executeQuery()
            ) {

                if (resultSet.next()) {

                    return new Caregiver(
                            resultSet.getInt(
                                    "caregiver_id"
                            ),
                            resultSet.getString(
                                    "name"
                            ),
                            resultSet.getString(
                                    "email"
                            ),
                            resultSet.getString(
                                    "phone_number"
                            )
                    );
                }
            }

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to get assigned caregiver: "
                            + e.getMessage(),
                    e
            );
        }

        return null;
    }

    public boolean existsById(int id) {

        String sql =
                "SELECT 1 FROM patients " +
                        "WHERE patient_id = ?";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    id
            );

            try (
                    ResultSet resultSet =
                            statement.executeQuery()
            ) {

                return resultSet.next();
            }

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to check patient: "
                            + e.getMessage(),
                    e
            );
        }
    }

    public void deleteById(int id) {

        String sql =
                "DELETE FROM patients " +
                        "WHERE patient_id = ?";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    id
            );

            statement.executeUpdate();

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to delete patient: "
                            + e.getMessage(),
                    e
            );
        }
    }

    private Patient mapPatient(
            ResultSet resultSet
    ) throws SQLException {

        String dateOfBirth =
                resultSet.getDate(
                        "date_of_birth"
                ).toString();

        Patient patient =
                new Patient(
                        resultSet.getInt(
                                "patient_id"
                        ),
                        resultSet.getString(
                                "name"
                        ),
                        resultSet.getString(
                                "email"
                        ),
                        resultSet.getString(
                                "phone_number"
                        ),
                        dateOfBirth,
                        resultSet.getString(
                                "emergency_contact"
                        )
                );

        int caregiverId =
                resultSet.getInt(
                        "caregiver_id"
                );

        if (
                !resultSet.wasNull()
                        && caregiverId > 0
        ) {

            Caregiver caregiver =
                    new Caregiver(
                            caregiverId,
                            resultSet.getString(
                                    "caregiver_name"
                            ),
                            resultSet.getString(
                                    "caregiver_email"
                            ),
                            resultSet.getString(
                                    "caregiver_phone"
                            )
                    );

            patient.setCaregiver(
                    caregiver
            );
        }

        return patient;
    }

    private void saveCaregiver(
            Caregiver caregiver
    ) {

        String sql =
                "INSERT INTO caregivers " +
                        "(caregiver_id, name, email, phone_number) " +
                        "VALUES (?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE " +
                        "name = VALUES(name), " +
                        "email = VALUES(email), " +
                        "phone_number = VALUES(phone_number)";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    caregiver.getId()
            );

            statement.setString(
                    2,
                    caregiver.getName()
            );

            statement.setString(
                    3,
                    caregiver.getEmail()
            );

            statement.setString(
                    4,
                    caregiver.getPhoneNumber()
            );

            statement.executeUpdate();

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to save caregiver: "
                            + e.getMessage(),
                    e
            );
        }
    }

    private String convertToSqlDate(
            String date
    ) {

        if (date == null || date.isBlank()) {

            throw new IllegalArgumentException(
                    "Date of birth cannot be empty."
            );
        }

        String[] parts =
                date.split("-");

        if (parts.length != 3) {

            throw new IllegalArgumentException(
                    "Invalid date format: "
                            + date
            );
        }

        /*
         * Existing application uses dd-MM-yyyy.
         */
        if (parts[0].length() == 2) {

            return parts[2]
                    + "-"
                    + parts[1]
                    + "-"
                    + parts[0];
        }

        return date;
    }
}