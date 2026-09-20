package com.carebridge.model;

import java.time.LocalDateTime;

public abstract class Task {

    private int taskId;
    private String title;
    private String description;
    private String date;
    private String time;
    private TaskStatus status;
    private TaskPriority priority;
    private LocalDateTime completedAt;

    public Task(
            int taskId,
            String title,
            String description,
            String date,
            String time,
            TaskPriority priority) {

        this.taskId = taskId;
        this.title = title;
        this.description = description;
        this.date = date;
        this.time = time;
        this.status = TaskStatus.PENDING;
        this.priority = priority;
        this.completedAt = null;
    }

    public int getTaskId() {
        return taskId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getDate() {
        return date;
    }

    public String getTime() {
        return time;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void setStatus(TaskStatus status) {

        this.status = status;

        if (status == TaskStatus.COMPLETED) {
            this.completedAt = LocalDateTime.now();
        } else {
            this.completedAt = null;
        }
    }

    public TaskPriority getPriority() {
        return priority;
    }

    public void setPriority(TaskPriority priority) {
        this.priority = priority;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public abstract String getTaskType();
}