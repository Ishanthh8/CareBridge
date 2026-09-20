package com.carebridge.service;

import com.carebridge.model.Alert;
import com.carebridge.model.AlertSeverity;

import java.util.List;

public class NotificationService {

    private final AlertService alertService;

    public NotificationService() {
        this.alertService = new AlertService();
    }

    public void sendNotification(
            int alertId,
            int patientId,
            String message,
            AlertSeverity severity) {

        alertService.createAlert(
                alertId,
                patientId,
                message,
                severity
        );
    }

    public List<Alert> getNotificationsForPatient(
            int patientId) {

        return alertService.getAlertsForPatient(
                patientId
        );
    }

    public List<Alert> getUnresolvedNotifications(
            int patientId) {

        return alertService.getUnresolvedAlerts(
                patientId
        );
    }

    public void markNotificationResolved(
            int alertId) {

        alertService.resolveAlert(alertId);
    }
}