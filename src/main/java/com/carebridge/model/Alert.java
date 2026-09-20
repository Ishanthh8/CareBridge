package com.carebridge.model;

import java.time.LocalDateTime;

public class Alert {

    private int alertId;
    private int patientId;
    private String message;
    private AlertSeverity severity;
    private boolean resolved;
    private LocalDateTime createdAt;
    private LocalDateTime resolvedAt;

    public Alert(
            int alertId,
            int patientId,
            String message,
            AlertSeverity severity) {

        this.alertId = alertId;
        this.patientId = patientId;
        this.message = message;
        this.severity = severity;
        this.resolved = false;
        this.createdAt = LocalDateTime.now();
    }

    public int getAlertId() {
        return alertId;
    }

    public int getPatientId() {
        return patientId;
    }

    public String getMessage() {
        return message;
    }

    public AlertSeverity getSeverity() {
        return severity;
    }

    public boolean isResolved() {
        return resolved;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void resolve() {

        resolved = true;
        resolvedAt = LocalDateTime.now();
    }
}