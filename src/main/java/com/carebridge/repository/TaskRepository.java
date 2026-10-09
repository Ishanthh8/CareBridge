package com.carebridge.repository;

import com.carebridge.config.DatabaseConnection;
import com.carebridge.model.AppointmentTask;
import com.carebridge.model.CarePlan;
import com.carebridge.model.Doctor;
import com.carebridge.model.ExerciseTask;
import com.carebridge.model.MedicationTask;
import com.carebridge.model.Task;
import com.carebridge.model.TaskPriority;
import com.carebridge.model.TaskStatus;
import com.carebridge.model.VitalCheckTask;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class TaskRepository {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");


    public void save(
            int carePlanId,
            Task task) {

        String sql =
                "INSERT INTO tasks ("
                        + "task_id, care_plan_id, task_type, "
                        + "title, description, task_date, task_time, "
                        + "status, priority, completed_at, "
                        + "medication_name, dosage, vital_type, "
                        + "duration_minutes, exercise_type, "
                        + "doctor_id, appointment_type, location"
                        + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, "
                        + "?, ?, ?, ?, ?, ?, ?, ?)";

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

            statement.setInt(
                    2,
                    carePlanId
            );

            statement.setString(
                    3,
                    task.getTaskType()
            );

            statement.setString(
                    4,
                    task.getTitle()
            );

            statement.setString(
                    5,
                    task.getDescription()
            );

            statement.setDate(
                    6,
                    java.sql.Date.valueOf(
                            LocalDate.parse(
                                    task.getDate(),
                                    DATE_FORMAT
                            )
                    )
            );

            statement.setTime(
                    7,
                    java.sql.Time.valueOf(
                            LocalTime.parse(
                                    task.getTime(),
                                    TIME_FORMAT
                            )
                    )
            );

            statement.setString(
                    8,
                    task.getStatus().name()
            );

            statement.setString(
                    9,
                    task.getPriority().name()
            );

            if (task.getCompletedAt() != null) {

                statement.setTimestamp(
                        10,
                        java.sql.Timestamp.valueOf(
                                task.getCompletedAt()
                        )
                );

            } else {

                statement.setTimestamp(
                        10,
                        null
                );
            }


            // MedicationTask-specific fields

            if (task instanceof MedicationTask medicationTask) {

                statement.setString(
                        11,
                        medicationTask.getMedicationName()
                );

                statement.setString(
                        12,
                        medicationTask.getDosage()
                );

            } else {

                statement.setString(11, null);
                statement.setString(12, null);
            }


            // VitalCheckTask-specific field

            if (task instanceof VitalCheckTask vitalCheckTask) {

                statement.setString(
                        13,
                        vitalCheckTask.getVitalType()
                );

            } else {

                statement.setString(13, null);
            }


            // ExerciseTask-specific fields

            if (task instanceof ExerciseTask exerciseTask) {

                statement.setInt(
                        14,
                        exerciseTask.getDurationMinutes()
                );

                statement.setString(
                        15,
                        exerciseTask.getExerciseType()
                );

            } else {

                statement.setObject(14, null);
                statement.setString(15, null);
            }


            // AppointmentTask-specific fields

            if (task instanceof AppointmentTask appointmentTask) {

                if (appointmentTask.getDoctor() != null) {

                    statement.setInt(
                            16,
                            appointmentTask
                                    .getDoctor()
                                    .getId()
                    );

                } else {

                    statement.setObject(16, null);
                }

                statement.setString(
                        17,
                        appointmentTask
                                .getAppointmentType()
                );

                statement.setString(
                        18,
                        appointmentTask
                                .getLocation()
                );

            } else {

                statement.setObject(16, null);
                statement.setString(17, null);
                statement.setString(18, null);
            }


            statement.executeUpdate();

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to save task: "
                            + e.getMessage(),
                    e
            );
        }
    }


    public List<Task> findByCarePlanId(
            int carePlanId) {

        List<Task> tasks =
                new ArrayList<>();

        String sql =
                "SELECT * FROM tasks "
                        + "WHERE care_plan_id = ? "
                        + "ORDER BY task_id";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    carePlanId
            );

            try (
                    ResultSet resultSet =
                            statement.executeQuery()
            ) {

                while (resultSet.next()) {

                    tasks.add(
                            mapTask(resultSet)
                    );
                }
            }

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to retrieve tasks: "
                            + e.getMessage(),
                    e
            );
        }

        return tasks;
    }


    public Task findById(int taskId) {

        String sql =
                "SELECT * FROM tasks "
                        + "WHERE task_id = ?";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    taskId
            );

            try (
                    ResultSet resultSet =
                            statement.executeQuery()
            ) {

                if (resultSet.next()) {

                    return mapTask(
                            resultSet
                    );
                }
            }

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to find task: "
                            + e.getMessage(),
                    e
            );
        }

        return null;
    }


    public boolean existsById(int taskId) {

        String sql =
                "SELECT COUNT(*) "
                        + "FROM tasks "
                        + "WHERE task_id = ?";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    taskId
            );

            try (
                    ResultSet resultSet =
                            statement.executeQuery()
            ) {

                if (resultSet.next()) {

                    return resultSet.getInt(1) > 0;
                }
            }

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to check task: "
                            + e.getMessage(),
                    e
            );
        }

        return false;
    }


    public void deleteById(int taskId) {

        String sql =
                "DELETE FROM tasks "
                        + "WHERE task_id = ?";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    taskId
            );

            statement.executeUpdate();

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to delete task: "
                            + e.getMessage(),
                    e
            );
        }
    }


    private Task mapTask(
            ResultSet resultSet)
            throws SQLException {

        int taskId =
                resultSet.getInt(
                        "task_id"
                );

        String title =
                resultSet.getString(
                        "title"
                );

        String description =
                resultSet.getString(
                        "description"
                );

        String date =
                resultSet.getDate(
                                "task_date"
                        )
                        .toLocalDate()
                        .format(
                                DATE_FORMAT
                        );

        String time =
                resultSet.getTime(
                                "task_time"
                        )
                        .toLocalTime()
                        .format(
                                TIME_FORMAT
                        );

        String taskType =
                resultSet.getString(
                        "task_type"
                );

        TaskPriority priority =
                TaskPriority.valueOf(
                        resultSet.getString(
                                "priority"
                        )
                );

        Task task;


        if ("MEDICATION".equals(taskType)) {

            task =
                    new MedicationTask(
                            taskId,
                            title,
                            description,
                            date,
                            time,
                            resultSet.getString(
                                    "medication_name"
                            ),
                            resultSet.getString(
                                    "dosage"
                            ),
                            priority
                    );


        } else if ("VITAL_CHECK".equals(taskType)) {

            task =
                    new VitalCheckTask(
                            taskId,
                            title,
                            description,
                            date,
                            time,
                            resultSet.getString(
                                    "vital_type"
                            ),
                            priority
                    );


        } else if ("EXERCISE".equals(taskType)) {

            task =
                    new ExerciseTask(
                            taskId,
                            title,
                            description,
                            date,
                            time,
                            resultSet.getInt(
                                    "duration_minutes"
                            ),
                            resultSet.getString(
                                    "exercise_type"
                            ),
                            priority
                    );


        } else if ("APPOINTMENT".equals(taskType)) {

            Doctor doctor = null;

            int doctorId =
                    resultSet.getInt(
                            "doctor_id"
                    );

            if (!resultSet.wasNull()) {

                doctor =
                        new Doctor(
                                doctorId,
                                "Doctor #" + doctorId,
                                "",
                                ""
                        );
            }

            task =
                    new AppointmentTask(
                            taskId,
                            title,
                            description,
                            date,
                            time,
                            doctor,
                            resultSet.getString(
                                    "appointment_type"
                            ),
                            resultSet.getString(
                                    "location"
                            ),
                            priority
                    );


        } else if ("GENERAL".equalsIgnoreCase(taskType)
                || "OTHER".equalsIgnoreCase(taskType)
                || taskType == null
                || taskType.isBlank()) {

            // General-purpose tasks do not have subtype-specific fields.
            // Older database rows may use OTHER; newer website forms use GENERAL.
            final String storedType =
                    taskType == null || taskType.isBlank()
                            ? "GENERAL"
                            : taskType.toUpperCase();

            task = new Task(
                    taskId,
                    title,
                    description,
                    date,
                    time,
                    priority
            ) {
                @Override
                public String getTaskType() {
                    return storedType;
                }
            };

        } else {

            // Unknown values are still displayed as general tasks instead of
            // crashing the notification scheduler while reading all tasks.
            final String storedType = taskType.toUpperCase();

            task = new Task(
                    taskId,
                    title,
                    description,
                    date,
                    time,
                    priority
            ) {
                @Override
                public String getTaskType() {
                    return storedType;
                }
            };
        }


        TaskStatus status =
                TaskStatus.valueOf(
                        resultSet.getString(
                                "status"
                        )
                );

        task.setStatus(status);

        java.sql.Timestamp completedTimestamp =
                resultSet.getTimestamp("completed_at");

        if (completedTimestamp != null
                && status == TaskStatus.COMPLETED) {

            task.setCompletedAt(
                    completedTimestamp.toLocalDateTime()
            );
        }
        return task;
    }
    public void updateStatus(
            int taskId,
            TaskStatus status,
            LocalDateTime completedAt) {

        String sql =
                "UPDATE tasks "
                        + "SET status = ?, completed_at = ? "
                        + "WHERE task_id = ?";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(
                    1,
                    status.name()
            );

            if (completedAt != null) {

                statement.setTimestamp(
                        2,
                        java.sql.Timestamp.valueOf(
                                completedAt
                        )
                );

            } else {

                statement.setTimestamp(
                        2,
                        null
                );
            }

            statement.setInt(
                    3,
                    taskId
            );

            int rowsUpdated =
                    statement.executeUpdate();

            if (rowsUpdated == 0) {

                throw new RuntimeException(
                        "Task not found with ID: "
                                + taskId
                );
            }

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to update task status: "
                            + e.getMessage(),
                    e
            );
        }
    }
}