package com.carebridge.service;

import com.carebridge.model.CarePlan;
import com.carebridge.model.Task;
import com.carebridge.model.TaskPriority;
import com.carebridge.model.TaskStatus;

import java.util.ArrayList;
import java.util.List;

public class TaskSearchService {

    public List<Task> searchByTitle(
            CarePlan carePlan,
            String keyword) {

        List<Task> result = new ArrayList<>();

        for (Task task : carePlan.getTasks()) {

            if (task.getTitle()
                    .toLowerCase()
                    .contains(keyword.toLowerCase())) {

                result.add(task);
            }
        }

        return result;
    }

    public List<Task> filterByStatus(
            CarePlan carePlan,
            TaskStatus status) {

        List<Task> result = new ArrayList<>();

        for (Task task : carePlan.getTasks()) {

            if (task.getStatus() == status) {
                result.add(task);
            }
        }

        return result;
    }

    public List<Task> filterByPriority(
            CarePlan carePlan,
            TaskPriority priority) {

        List<Task> result = new ArrayList<>();

        for (Task task : carePlan.getTasks()) {

            if (task.getPriority() == priority) {
                result.add(task);
            }
        }

        return result;
    }
}