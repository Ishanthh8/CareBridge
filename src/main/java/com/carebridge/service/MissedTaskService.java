package com.carebridge.service;

import com.carebridge.model.Task;
import com.carebridge.model.TaskStatus;
import com.carebridge.repository.TaskRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class MissedTaskService {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    private TaskRepository taskRepository;

    public MissedTaskService() {
        taskRepository = new TaskRepository();
    }

    public void markMissedTasks(List<Task> tasks) {

        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();

        for (Task task : tasks) {

            if (task.getStatus() != TaskStatus.PENDING) {
                continue;
            }

            LocalDate taskDate =
                    LocalDate.parse(
                            task.getDate(),
                            DATE_FORMAT
                    );

            LocalTime taskTime =
                    LocalTime.parse(
                            task.getTime(),
                            TIME_FORMAT
                    );

            boolean overdue =
                    taskDate.isBefore(today)
                            || (taskDate.equals(today)
                            && taskTime.isBefore(now));

            if (overdue) {

                task.setStatus(
                        TaskStatus.MISSED
                );

                taskRepository.updateStatus(
                        task.getTaskId(),
                        TaskStatus.MISSED,
                        null
                );
            }
        }
    }
}