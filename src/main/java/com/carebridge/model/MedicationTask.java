package com.carebridge.model;

public class MedicationTask extends Task {

    private String medicationName;
    private String dosage;

    public MedicationTask(
            int taskId,
            String title,
            String description,
            String date,
            String time,
            String medicationName,
            String dosage,
            TaskPriority priority) {

        super(taskId, title, description, date, time, priority);

        this.medicationName = medicationName;
        this.dosage = dosage;
    }

    public String getMedicationName() {
        return medicationName;
    }

    public String getDosage() {
        return dosage;
    }

    @Override
    public String getTaskType() {
        return "MEDICATION";
    }
}