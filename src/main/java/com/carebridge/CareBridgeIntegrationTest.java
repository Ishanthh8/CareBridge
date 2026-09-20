package com.carebridge;

import com.carebridge.model.Alert;
import com.carebridge.model.AlertSeverity;
import com.carebridge.model.AuditLog;
import com.carebridge.model.Caregiver;
import com.carebridge.model.CarePlan;
import com.carebridge.model.HealthObservation;
import com.carebridge.model.Patient;
import com.carebridge.model.Task;
import com.carebridge.model.TaskStatus;
import com.carebridge.model.TimelineEvent;
import com.carebridge.repository.CarePlanRepository;
import com.carebridge.repository.PatientRepository;
import com.carebridge.repository.TaskRepository;
import com.carebridge.service.AlertService;
import com.carebridge.service.AuditLogService;
import com.carebridge.service.CareDashboardService;
import com.carebridge.service.HealthObservationService;
import com.carebridge.service.MissedTaskService;
import com.carebridge.service.TaskAssignmentService;
import com.carebridge.service.TimelineService;

import java.util.List;

public class CareBridgeIntegrationTest {

    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println("   CAREBRIDGE INTEGRATION TEST");
        System.out.println("========================================");

        PatientRepository patientRepository =
                new PatientRepository();

        CarePlanRepository carePlanRepository =
                new CarePlanRepository();

        TaskRepository taskRepository =
                new TaskRepository();

        Patient patient =
                patientRepository.findAll().get(0);

        if (patient == null) {
            throw new RuntimeException(
                    "Integration test failed: patient not found."
            );
        }

        System.out.println();
        System.out.println(
                "1. Patient loaded: " +
                        patient.getName()
        );

        CarePlan carePlan =
                carePlanRepository.findAll().get(0);

        if (carePlan == null) {
            throw new RuntimeException(
                    "Integration test failed: care plan not found."
            );
        }

        patient.setCarePlan(carePlan);

        System.out.println(
                "2. Care plan loaded: " +
                        carePlan.getPlanName()
        );

        List<Task> tasks =
                taskRepository.findByCarePlanId(
                        carePlan.getCarePlanId()
                );

        if (tasks.isEmpty()) {
            throw new RuntimeException(
                    "Integration test failed: no tasks found."
            );
        }

        for (Task task : tasks) {
            carePlan.addTask(task);
        }

        System.out.println(
                "3. Tasks loaded: " +
                        tasks.size()
        );

        TaskAssignmentService assignmentService =
                new TaskAssignmentService();

        Caregiver caregiver =
                new Caregiver(
                        301,
                        "Integration Caregiver",
                        "integration@example.com",
                        "9000000030"
                );

        Task selectedTask =
                tasks.get(0);

        assignmentService.assignTask(
                selectedTask,
                caregiver
        );

        if (!assignmentService.isTaskAssigned(
                selectedTask)) {

            throw new RuntimeException(
                    "Integration test failed: task assignment failed."
            );
        }

        System.out.println(
                "4. Task assigned to caregiver: " +
                        caregiver.getName()
        );

        MissedTaskService missedTaskService =
                new MissedTaskService();

        missedTaskService.markMissedTasks(tasks);

        long missedCount =
                tasks.stream()
                        .filter(task ->
                                task.getStatus() ==
                                        TaskStatus.MISSED)
                        .count();

        System.out.println(
                "5. Missed-task processing completed. " +
                        "Missed tasks: " +
                        missedCount
        );

        AlertService alertService =
                new AlertService();

        for (Task task : tasks) {

            if (task.getStatus() ==
                    TaskStatus.MISSED) {

                alertService.createAlert(
                        task.getTaskId(),
                        patient.getId(),
                        "Missed task: " +
                                task.getTitle(),
                        AlertSeverity.WARNING
                );
            }
        }

        List<Alert> alerts =
                alertService.getAlertsForPatient(
                        patient.getId()
                );

        if (alerts.isEmpty()) {
            throw new RuntimeException(
                    "Integration test failed: alert generation failed."
            );
        }

        System.out.println(
                "6. Alerts generated: " +
                        alerts.size()
        );

        HealthObservationService observationService =
                new HealthObservationService();

        int observationId = 6001;

        HealthObservation oldObservation =
                observationService.getObservation(
                        observationId
                );

        if (oldObservation != null) {
            observationService.deleteObservation(
                    observationId
            );
        }

        HealthObservation observation =
                new HealthObservation(
                        observationId,
                        patient.getId(),
                        "Blood Pressure",
                        118.0,
                        "mmHg",
                        "Integration test observation"
                );

        observationService.addObservation(
                observation
        );

        HealthObservation retrievedObservation =
                observationService.getObservation(
                        observationId
                );

        if (retrievedObservation == null) {
            throw new RuntimeException(
                    "Integration test failed: health observation persistence failed."
            );
        }

        System.out.println(
                "7. Health observation saved and retrieved."
        );

        AuditLogService auditLogService =
                new AuditLogService();

        auditLogService.record(
                9001,
                patient.getId(),
                "PATIENT",
                "INTEGRATION_TEST",
                "CareBridge end-to-end flow executed"
        );

        List<AuditLog> auditLogs =
                auditLogService.getLogsByActor(
                        patient.getId()
                );

        if (auditLogs.isEmpty()) {
            throw new RuntimeException(
                    "Integration test failed: audit logging failed."
            );
        }

        System.out.println(
                "8. Audit log recorded."
        );

        TimelineService timelineService =
                new TimelineService();

        timelineService.addEvent(
                new TimelineEvent(
                        9002,
                        patient.getId(),
                        "INTEGRATION_TEST",
                        "CareBridge end-to-end flow completed"
                )
        );

        List<TimelineEvent> timeline =
                timelineService.getPatientTimeline(
                        patient.getId()
                );

        if (timeline.isEmpty()) {
            throw new RuntimeException(
                    "Integration test failed: timeline event was not recorded."
            );
        }

        System.out.println(
                "9. Timeline event recorded."
        );

        CareDashboardService dashboardService =
                new CareDashboardService(
                        assignmentService,
                        alertService
                );

        System.out.println();
        System.out.println(
                "10. Generating integrated care dashboard..."
        );

        dashboardService.printDashboard(
                patient
        );

        observationService.deleteObservation(
                observationId
        );

        System.out.println();
        System.out.println(
                "========================================"
        );
        System.out.println(
                "   END-TO-END INTEGRATION TEST PASSED"
        );
        System.out.println(
                "========================================"
        );
    }
}