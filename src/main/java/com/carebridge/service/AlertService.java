package com.carebridge.service;

import com.carebridge.model.Alert;
import com.carebridge.model.AlertSeverity;

import java.util.ArrayList;
import java.util.List;

public class AlertService {

    private List<Alert> alerts =
            new ArrayList<>();

    public void createAlert(Alert alert) {

        alerts.add(alert);
    }

    public void createAlert(
            int alertId,
            int patientId,
            String message,
            AlertSeverity severity) {

        alerts.add(
                new Alert(
                        alertId,
                        patientId,
                        message,
                        severity
                )
        );
    }

    public List<Alert> getAlertsForPatient(
            int patientId) {

        List<Alert> result =
                new ArrayList<>();

        for (Alert alert : alerts) {

            if (alert.getPatientId() == patientId) {
                result.add(alert);
            }
        }

        return result;
    }

    public List<Alert> getUnresolvedAlerts(
            int patientId) {

        List<Alert> result =
                new ArrayList<>();

        for (Alert alert : alerts) {

            if (alert.getPatientId() == patientId
                    && !alert.isResolved()) {

                result.add(alert);
            }
        }

        return result;
    }

    public void resolveAlert(int alertId) {

        for (Alert alert : alerts) {

            if (alert.getAlertId() == alertId) {

                alert.resolve();
                return;
            }
        }
    }
}