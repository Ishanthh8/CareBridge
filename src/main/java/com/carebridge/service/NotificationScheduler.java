package com.carebridge.service;

import com.carebridge.config.DatabaseConnection;
import com.carebridge.model.CarePlan;
import com.carebridge.model.Task;
import com.carebridge.repository.CarePlanRepository;
import com.carebridge.repository.TaskRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class NotificationScheduler {

    private final CarePlanRepository carePlanRepository =
            new CarePlanRepository();

    private final TaskRepository taskRepository =
            new TaskRepository();

    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor();

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    private static final int REMINDER_MINUTES = 15;

    private final Set<String> notificationsCreated =
            new HashSet<>();

    public void start() {

        scheduler.scheduleAtFixedRate(
                this::checkNotifications,
                0,
                1,
                TimeUnit.MINUTES
        );

        System.out.println(
                "Notification scheduler started. Using MySQL; Twilio disabled."
        );
    }

    private void checkNotifications() {

        try {

            List<Task> tasks = getAllTasks();

            LocalDateTime now = LocalDateTime.now();

            for (Task task : tasks) {

                if (task == null || task.getStatus() == null) {
                    continue;
                }

                LocalDateTime due = getTaskDateTime(task);

                if (due == null) {
                    continue;
                }

                String status = task.getStatus().name();

                if ("PENDING".equals(status)) {

                    long minutesUntilDue =
                            Duration.between(now, due).toMinutes();

                    // Patient reminder 15 minutes before the task.
                    if (!due.isBefore(now)
                            && minutesUntilDue <= REMINDER_MINUTES) {

                        createNotificationOnce(
                                task,
                                "PATIENT",
                                "Reminder: your task '"
                                        + task.getTitle()
                                        + "' is due at "
                                        + task.getTime()
                                        + "."
                        );
                    }

                    // Caregiver alert after the task becomes overdue.
                    if (due.isBefore(now)) {
                        createCaregiverAlertOnce(task);
                    }

                } else if ("MISSED".equals(status)) {

                    createCaregiverAlertOnce(task);
                }
            }

        } catch (Exception e) {

            System.err.println(
                    "Notification scheduler error: "
                            + e.getMessage()
            );

            e.printStackTrace();
        }
    }

    private void createCaregiverAlertOnce(Task task) {

        String patientName = getPatientName(task.getTaskId());

        if (patientName == null || patientName.isBlank()) {
            patientName = "the patient";
        }

        createNotificationOnce(
                task,
                "CAREGIVER",
                "Caregiver alert: task '"
                        + task.getTitle()
                        + "' for "
                        + patientName
                        + " was not completed by "
                        + task.getTime()
                        + "."
        );
    }

    private void createNotificationOnce(
            Task task,
            String role,
            String message
    ) {

        String key = task.getTaskId() + ":" + role;

        if (notificationsCreated.contains(key)) {
            return;
        }

        if (saveInAppNotification(task, role, message)) {

            notificationsCreated.add(key);

            System.out.println(
                    "Saved "
                            + role
                            + " notification for task "
                            + task.getTaskId()
            );
        }
    }

    private boolean saveInAppNotification(
            Task task,
            String role,
            String message
    ) {

        String sql =
                "INSERT INTO notifications "
                        + "(task_id, recipient_role, message, "
                        + "task_date, task_time, is_read, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, 0, CURRENT_TIMESTAMP)";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(1, task.getTaskId());
            statement.setString(2, role);
            statement.setString(3, message);
            statement.setString(4, task.getDate());
            statement.setString(5, task.getTime());

            return statement.executeUpdate() == 1;

        } catch (Exception e) {

            System.err.println(
                    "Could not save "
                            + role
                            + " notification for task "
                            + task.getTaskId()
                            + ": "
                            + e.getMessage()
            );

            return false;
        }
    }

    private String getPatientName(int taskId) {

        String sql =
                "SELECT p.name FROM tasks t "
                        + "JOIN patient_care_plans pcp "
                        + "ON t.care_plan_id = pcp.care_plan_id "
                        + "JOIN patients p "
                        + "ON pcp.patient_id = p.patient_id "
                        + "WHERE t.task_id = ?";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(1, taskId);

            try (ResultSet rs = statement.executeQuery()) {

                if (rs.next()) {
                    return rs.getString("name");
                }
            }

        } catch (Exception e) {

            System.err.println(
                    "Could not retrieve patient name for task "
                            + taskId
                            + ": "
                            + e.getMessage()
            );
        }

        return null;
    }

    private LocalDateTime getTaskDateTime(Task task) {

        try {

            LocalDate date =
                    LocalDate.parse(
                            task.getDate(),
                            DATE_FORMAT
                    );

            LocalTime time =
                    LocalTime.parse(
                            task.getTime(),
                            TIME_FORMAT
                    );

            return LocalDateTime.of(date, time);

        } catch (Exception e) {

            System.err.println(
                    "Invalid date/time for task "
                            + task.getTaskId()
                            + " (date='"
                            + task.getDate()
                            + "', time='"
                            + task.getTime()
                            + "'): "
                            + e.getMessage()
            );

            return null;
        }
    }

    private List<Task> getAllTasks() {

        List<Task> allTasks = new ArrayList<>();

        List<CarePlan> carePlans =
                carePlanRepository.findAll();

        if (carePlans == null) {
            return allTasks;
        }

        for (CarePlan carePlan : carePlans) {

            if (carePlan == null) {
                continue;
            }

            List<Task> tasks =
                    taskRepository.findByCarePlanId(
                            carePlan.getCarePlanId()
                    );

            if (tasks != null) {
                allTasks.addAll(tasks);
            }
        }

        return allTasks;
    }

    public void stop() {

        scheduler.shutdown();

        System.out.println(
                "Notification scheduler stopped."
        );
    }
}