package com.carebridge.model;

public class ExerciseTask extends Task {

    private int durationMinutes;
    private String exerciseType;

    public ExerciseTask(
            int taskId,
            String title,
            String description,
            String date,
            String time,
            int durationMinutes,
            String exerciseType,
            TaskPriority priority) {

        super(taskId, title, description, date, time, priority);

        this.durationMinutes = durationMinutes;
        this.exerciseType = exerciseType;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public String getExerciseType() {
        return exerciseType;
    }

    @Override
    public String getTaskType() {
        return "EXERCISE";
    }
}