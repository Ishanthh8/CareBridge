package com.carebridge;

import com.carebridge.model.Alert;
import com.carebridge.model.AlertSeverity;
import com.carebridge.service.NotificationService;

import java.util.List;

public class NotificationServiceTest {

    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println("   NOTIFICATION SERVICE TEST");
        System.out.println("========================================");

        NotificationService notificationService =
                new NotificationService();

        int patientId = 1;
        int alertId = 11001;

        System.out.println();
        System.out.println("1. Sending notification...");

        notificationService.sendNotification(
                alertId,
                patientId,
                "Test notification from CareBridge",
                AlertSeverity.INFO
        );

        List<Alert> notifications =
                notificationService.getNotificationsForPatient(
                        patientId
                );

        if (notifications.size() != 1) {

            throw new RuntimeException(
                    "Notification creation test failed."
            );
        }

        System.out.println(
                "Notification created successfully."
        );

        Alert notification =
                notifications.get(0);

        System.out.println(
                "Alert ID: " +
                        notification.getAlertId()
        );

        System.out.println(
                "Message: " +
                        notification.getMessage()
        );

        System.out.println(
                "Severity: " +
                        notification.getSeverity()
        );

        System.out.println(
                "Resolved: " +
                        notification.isResolved()
        );

        System.out.println();
        System.out.println(
                "2. Checking unresolved notifications..."
        );

        List<Alert> unresolved =
                notificationService.getUnresolvedNotifications(
                        patientId
                );

        if (unresolved.size() != 1) {

            throw new RuntimeException(
                    "Unresolved notification test failed."
            );
        }

        System.out.println(
                "Unresolved notifications: " +
                        unresolved.size()
        );

        System.out.println();
        System.out.println(
                "3. Resolving notification..."
        );

        notificationService.markNotificationResolved(
                alertId
        );

        List<Alert> unresolvedAfterResolution =
                notificationService.getUnresolvedNotifications(
                        patientId
                );

        if (!unresolvedAfterResolution.isEmpty()) {

            throw new RuntimeException(
                    "Notification resolution test failed."
            );
        }

        System.out.println(
                "Notification resolved successfully."
        );

        System.out.println(
                "Unresolved notifications after resolution: " +
                        unresolvedAfterResolution.size()
        );

        System.out.println();
        System.out.println("========================================");
        System.out.println(
                "   NOTIFICATION SERVICE TEST PASSED"
        );
        System.out.println("========================================");
    }
}