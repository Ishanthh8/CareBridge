package com.carebridge.service;

import com.carebridge.model.Task;
import com.carebridge.model.TaskStatus;
import com.carebridge.repository.TaskRepository;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ReminderService {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    private static final int DEFAULT_REMINDER_MINUTES = 30;

    private final TaskRepository taskRepository;

    public ReminderService() {
        this.taskRepository = new TaskRepository();
    }

    public ReminderService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    /**
     * Checks all tasks belonging to a care plan and displays
     * reminders for tasks that are due within the reminder window.
     */
    public void checkReminders(int carePlanId) {

        List<Task> tasks =
                taskRepository.findByCarePlanId(carePlanId);

        LocalDateTime now =
                LocalDateTime.now();

        System.out.println();
        System.out.println("===== REMINDER CHECK =====");

        boolean reminderFound = false;

        for (Task task : tasks) {

            if (shouldRemind(task, now)) {

                long minutesUntilDue =
                        getMinutesUntilDue(task, now);

                System.out.println(
                        "REMINDER: "
                                + task.getTitle()
                                + " is due in "
                                + minutesUntilDue
                                + " minute(s)."
                );

                reminderFound = true;
            }
        }

        if (!reminderFound) {

            System.out.println(
                    "No tasks require a reminder right now."
            );
        }

        System.out.println("==========================");
    }

    /**
     * Determines whether a task should currently trigger
     * a reminder.
     */
    public boolean shouldRemind(
            Task task,
            LocalDateTime now) {

        if (task == null) {
            return false;
        }

        if (task.getStatus() != TaskStatus.PENDING) {
            return false;
        }

        LocalDateTime dueDateTime =
                getDueDateTime(task);

        if (dueDateTime == null) {
            return false;
        }

        LocalDateTime reminderStart =
                dueDateTime.minusMinutes(
                        DEFAULT_REMINDER_MINUTES
                );

        return !now.isBefore(reminderStart)
                && now.isBefore(dueDateTime);
    }

    /**
     * Calculates the number of minutes remaining before
     * the task is due.
     */
    public long getMinutesUntilDue(
            Task task,
            LocalDateTime now) {

        LocalDateTime dueDateTime =
                getDueDateTime(task);

        if (dueDateTime == null) {
            return -1;
        }

        return Duration.between(
                now,
                dueDateTime
        ).toMinutes();
    }

    /**
     * Converts the task's stored date and time into a
     * LocalDateTime.
     */
    private LocalDateTime getDueDateTime(
            Task task) {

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

            return LocalDateTime.of(
                    date,
                    time
            );

        } catch (Exception e) {

            return null;
        }
    }
}