package com.carebridge.exception;

public class TaskNotFoundException extends RuntimeException {

    public TaskNotFoundException(int taskId) {
        super("Task not found with ID: " + taskId);
    }
}