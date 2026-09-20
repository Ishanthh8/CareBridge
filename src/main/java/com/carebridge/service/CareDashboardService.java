package com.carebridge.service;

import com.carebridge.model.Alert;
import com.carebridge.model.CarePlan;
import com.carebridge.model.Patient;
import com.carebridge.model.Task;
import com.carebridge.model.TaskStatus;

import java.util.List;

public class CareDashboardService {

    private TaskAssignmentService taskAssignmentService;
    private AlertService alertService;

    public CareDashboardService(
            TaskAssignmentService taskAssignmentService,
            AlertService alertService) {

        this.taskAssignmentService =
                taskAssignmentService;

        this.alertService = alertService;
    }

    public void printDashboard(Patient patient) {

        System.out.println(
                "===== DAILY CARE DASHBOARD ====="
        );

        System.out.println(
                "Patient: " + patient.getName()
        );

        CarePlan carePlan =
                patient.getCarePlan();

        if (carePlan == null) {

            System.out.println(
                    "No active care plan."
            );

            return;
        }

        List<Task> tasks =
                carePlan.getTasks();

        int completed = 0;
        int pending = 0;
        int missed = 0;

        for (Task task : tasks) {

            if (task.getStatus()
                    == TaskStatus.COMPLETED) {

                completed++;

            } else if (task.getStatus()
                    == TaskStatus.PENDING) {

                pending++;

            } else if (task.getStatus()
                    == TaskStatus.MISSED) {

                missed++;
            }
        }

        System.out.println(
                "Care Plan: "
                        + carePlan.getPlanName()
        );

        System.out.println(
                "Total Tasks: "
                        + tasks.size()
        );

        System.out.println(
                "Completed: " + completed
        );

        System.out.println(
                "Pending: " + pending
        );

        System.out.println(
                "Missed: " + missed
        );

        System.out.println(
                "Unresolved Alerts: "
                        + alertService
                        .getUnresolvedAlerts(
                                patient.getId()
                        )
                        .size()
        );

        System.out.println();
        System.out.println("----- TASKS -----");

        for (Task task : tasks) {

            String caregiver = "Not assigned";

            if (taskAssignmentService
                    .getAssignedCaregiver(task)
                    != null) {

                caregiver =
                        taskAssignmentService
                                .getAssignedCaregiver(task)
                                .getName();
            }

            System.out.println(
                    task.getTitle()
                            + " | "
                            + task.getStatus()
                            + " | "
                            + task.getPriority()
                            + " | Caregiver: "
                            + caregiver
            );
        }

        System.out.println();
        System.out.println("----- ALERTS -----");

        for (Alert alert :
                alertService
                        .getUnresolvedAlerts(
                                patient.getId())) {

            System.out.println(
                    alert.getSeverity()
                            + " | "
                            + alert.getMessage()
            );
        }

        System.out.println(
                "=============================="
        );
    }
}