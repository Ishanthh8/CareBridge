package com.carebridge.model;

public class VitalCheckTask extends Task {

    private String vitalType;

    public VitalCheckTask(
            int taskId,
            String title,
            String description,
            String date,
            String time,
            String vitalType,
            TaskPriority priority) {

        super(taskId, title, description, date, time, priority);

        this.vitalType = vitalType;
    }

    public String getVitalType() {
        return vitalType;
    }

    @Override
    public String getTaskType() {
        return "VITAL_CHECK";
    }
}