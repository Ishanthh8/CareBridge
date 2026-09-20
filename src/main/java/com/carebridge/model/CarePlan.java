package com.carebridge.model;

import java.util.ArrayList;
import java.util.List;

public class CarePlan {

    private int carePlanId;
    private String planName;
    private String description;

    private List<Task> tasks;

    public CarePlan(
            int carePlanId,
            String planName,
            String description) {

        this.carePlanId = carePlanId;
        this.planName = planName;
        this.description = description;

        this.tasks = new ArrayList<>();
    }

    public int getCarePlanId() {
        return carePlanId;
    }

    public String getPlanName() {
        return planName;
    }

    public String getDescription() {
        return description;
    }

    public List<Task> getTasks() {
        return tasks;
    }

    public void addTask(Task task) {
        tasks.add(task);
    }
}