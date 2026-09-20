package com.carebridge.service;

import com.carebridge.config.DatabaseConnection;
import com.carebridge.model.Caregiver;
import com.carebridge.model.Task;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TaskAssignmentService {

    public void assignTask(
            Task task,
            Caregiver caregiver) {

        saveCaregiver(caregiver);

        String sql =
                "UPDATE tasks SET caregiver_id = ? " +
                        "WHERE task_id = ?";

        executeAssignment(
                sql,
                caregiver.getId(),
                task.getTaskId()
        );
    }

    public void reassignTask(
            Task task,
            Caregiver newCaregiver) {

        saveCaregiver(newCaregiver);

        String sql =
                "UPDATE tasks SET caregiver_id = ? " +
                        "WHERE task_id = ?";

        executeAssignment(
                sql,
                newCaregiver.getId(),
                task.getTaskId()
        );
    }

    public void unassignTask(Task task) {

        String sql =
                "UPDATE tasks SET caregiver_id = NULL " +
                        "WHERE task_id = ?";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    task.getTaskId()
            );

            statement.executeUpdate();

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to unassign task: "
                            + e.getMessage(),
                    e
            );
        }
    }

    public Caregiver getAssignedCaregiver(
            Task task) {

        String sql =
                "SELECT c.caregiver_id, c.name, c.email, " +
                        "c.phone_number " +
                        "FROM caregivers c " +
                        "JOIN tasks t " +
                        "ON c.caregiver_id = t.caregiver_id " +
                        "WHERE t.task_id = ?";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    task.getTaskId()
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
                    "Failed to retrieve task assignment: "
                            + e.getMessage(),
                    e
            );
        }

        return null;
    }

    public boolean isTaskAssigned(Task task) {

        return getAssignedCaregiver(task) != null;
    }

    public List<Task> getTasksForCaregiver(
            Caregiver caregiver,
            List<Task> allTasks) {

        List<Task> result =
                new ArrayList<>();

        for (Task task : allTasks) {

            Caregiver assigned =
                    getAssignedCaregiver(task);

            if (assigned != null
                    && assigned.getId()
                    == caregiver.getId()) {

                result.add(task);
            }
        }

        return result;
    }

    private void saveCaregiver(
            Caregiver caregiver) {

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

    private void executeAssignment(
            String sql,
            int caregiverId,
            int taskId) {

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    caregiverId
            );

            statement.setInt(
                    2,
                    taskId
            );

            int rows =
                    statement.executeUpdate();

            if (rows == 0) {

                throw new RuntimeException(
                        "Task not found with ID: "
                                + taskId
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
}