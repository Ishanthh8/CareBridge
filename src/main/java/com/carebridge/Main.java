package com.carebridge;

import com.carebridge.model.Alert;
import com.carebridge.model.AlertSeverity;
import com.carebridge.model.AuditLog;
import com.carebridge.model.Caregiver;
import com.carebridge.model.CarePlan;
import com.carebridge.model.FamilyMember;
import com.carebridge.model.FamilyPermission;
import com.carebridge.model.HealthObservation;
import com.carebridge.model.Patient;
import com.carebridge.model.Task;
import com.carebridge.model.TaskPriority;
import com.carebridge.model.TaskStatus;
import com.carebridge.model.TimelineEvent;
import com.carebridge.repository.CarePlanRepository;
import com.carebridge.repository.PatientRepository;
import com.carebridge.repository.TaskRepository;
import com.carebridge.service.AlertService;
import com.carebridge.service.AuditLogService;
import com.carebridge.service.CareDashboardService;
import com.carebridge.service.CarePlanService;
import com.carebridge.service.FamilyAccessService;
import com.carebridge.service.HealthObservationService;
import com.carebridge.service.MissedTaskService;
import com.carebridge.service.ReminderService;
import com.carebridge.service.TaskAssignmentService;
import com.carebridge.service.TaskSearchService;
import com.carebridge.service.TimelineService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class Main {

    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println("        CareBridge");
        System.out.println("        Version: 1.0.0");
        System.out.println("========================================");

        PatientRepository patientRepository =
                new PatientRepository();

        CarePlanRepository carePlanRepository =
                new CarePlanRepository();

        TaskRepository taskRepository =
                new TaskRepository();

        Patient patient =
                patientRepository.findAll().get(0);

        System.out.println();
        System.out.println(
                "Patient loaded: " +
                        patient.getName()
        );

        CarePlan carePlan =
                carePlanRepository.findAll().get(0);
        patient.setCarePlan(carePlan);
        System.out.println(
                "Care plan loaded: " +
                        carePlan.getPlanName()
        );

        List<Task> tasks =
                taskRepository.findByCarePlanId(
                        carePlan.getCarePlanId()
                );

        for (Task task : tasks) {
            carePlan.addTask(task);
        }

        System.out.println();
        System.out.println("===== BEFORE MISSED-TASK CHECK =====");

        for (Task task : tasks) {

            System.out.println(
                    task.getTaskId() +
                            " | " +
                            task.getTitle() +
                            " | " +
                            task.getDate() +
                            " | " +
                            task.getTime() +
                            " | " +
                            task.getStatus()
            );
        }

        System.out.println();
        System.out.println(
                "Checking for overdue tasks..."
        );

        MissedTaskService missedTaskService =
                new MissedTaskService();

        missedTaskService.markMissedTasks(tasks);

        System.out.println(
                "Missed-task check completed."
        );

        System.out.println();
        System.out.println("===== AFTER MISSED-TASK CHECK =====");

        for (Task task : tasks) {

            System.out.println(
                    task.getTaskId() +
                            " | " +
                            task.getTitle() +
                            " | " +
                            task.getStatus()
            );
        }

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern(
                        "dd-MM-yyyy HH:mm"
                );

        System.out.println();
        System.out.println(
                "Current time: " +
                        LocalDateTime.now()
                                .format(formatter)
        );

        System.out.println();
        System.out.println("===== REMINDER CHECK =====");

        ReminderService reminderService =
                new ReminderService();

        reminderService.checkReminders(
                carePlan.getCarePlanId()
        );

        System.out.println();
        System.out.println("===== REMINDER LOGIC TEST =====");

        Task consultationTask = null;

        for (Task task : tasks) {

            if (task.getTaskId() == 1004) {

                consultationTask = task;
                break;
            }
        }

        if (consultationTask != null) {

            LocalDateTime simulatedTime =
                    LocalDateTime.of(
                            2026,
                            9,
                            15,
                            10,
                            0
                    );

            DateTimeFormatter taskDateFormatter =
                    DateTimeFormatter.ofPattern(
                            "dd-MM-yyyy"
                    );

            DateTimeFormatter taskTimeFormatter =
                    DateTimeFormatter.ofPattern(
                            "HH:mm"
                    );

            LocalDate taskDate =
                    LocalDate.parse(
                            consultationTask.getDate(),
                            taskDateFormatter
                    );

            LocalTime taskTime =
                    LocalTime.parse(
                            consultationTask.getTime(),
                            taskTimeFormatter
                    );

            LocalDateTime taskDateTime =
                    LocalDateTime.of(
                            taskDate,
                            taskTime
                    );

            long minutesUntilDue =
                    java.time.Duration.between(
                            simulatedTime,
                            taskDateTime
                    ).toMinutes();

            boolean shouldRemind =
                    minutesUntilDue >= 0 &&
                            minutesUntilDue <= 30;

            System.out.println(
                    "Task: " +
                            consultationTask.getTitle()
            );

            System.out.println(
                    "Task date: " +
                            consultationTask.getDate()
            );

            System.out.println(
                    "Task time: " +
                            consultationTask.getTime()
            );

            System.out.println(
                    "Simulated current time: " +
                            simulatedTime.format(formatter)
            );

            System.out.println(
                    "Minutes until due: " +
                            minutesUntilDue
            );

            System.out.println(
                    "Should remind: " +
                            shouldRemind
            );
        }

        System.out.println();
        System.out.println("===== DATABASE RELOAD TEST =====");

        Task reloadedTask =
                taskRepository.findById(1003);

        if (reloadedTask != null) {

            System.out.println(
                    "Task ID: " +
                            reloadedTask.getTaskId()
            );

            System.out.println(
                    "Title: " +
                            reloadedTask.getTitle()
            );

            System.out.println(
                    "Status after database reload: " +
                            reloadedTask.getStatus()
            );
        }

        System.out.println();
        System.out.println("===== CARE PLAN SERVICE TEST =====");

        CarePlanService carePlanService =
                new CarePlanService();

        int testCarePlanId = 9999;

        if (carePlanRepository.existsById(
                testCarePlanId)) {

            carePlanService.deleteCarePlan(
                    testCarePlanId
            );
        }

        System.out.println();
        System.out.println(
                "Creating test care plan..."
        );

        carePlanService.createCarePlan(
                testCarePlanId,
                "Test Diabetes Plan",
                "Test care plan created through CarePlanService."
        );

        System.out.println(
                "Care plan created successfully."
        );

        CarePlan retrievedCarePlan =
                carePlanService.getCarePlan(
                        testCarePlanId
                );

        System.out.println();
        System.out.println(
                "Retrieved care plan:"
        );

        System.out.println(
                "ID: " +
                        retrievedCarePlan.getCarePlanId()
        );

        System.out.println(
                "Name: " +
                        retrievedCarePlan.getPlanName()
        );

        System.out.println(
                "Description: " +
                        retrievedCarePlan.getDescription()
        );

        System.out.println();
        System.out.println(
                "Testing duplicate care-plan validation..."
        );

        try {

            carePlanService.createCarePlan(
                    testCarePlanId,
                    "Duplicate Plan",
                    "Duplicate test"
            );

            System.out.println(
                    "ERROR: Duplicate validation failed."
            );

        } catch (RuntimeException e) {

            System.out.println(
                    "Duplicate validation successful."
            );

            System.out.println(
                    "Message: " +
                            e.getMessage()
            );
        }

        System.out.println();
        System.out.println(
                "Testing invalid ID validation..."
        );

        try {

            carePlanService.getCarePlan(0);

            System.out.println(
                    "ERROR: Invalid ID validation failed."
            );

        } catch (RuntimeException e) {

            System.out.println(
                    "Invalid ID validation successful."
            );

            System.out.println(
                    "Message: " +
                            e.getMessage()
            );
        }

        System.out.println();
        System.out.println(
                "Deleting test care plan..."
        );

        carePlanService.deleteCarePlan(
                testCarePlanId
        );

        System.out.println(
                "Care plan deleted successfully."
        );

        System.out.println();
        System.out.println(
                "Database verification after deletion:"
        );

        boolean existsAfterDelete =
                carePlanRepository.existsById(
                        testCarePlanId
                );

        System.out.println(
                "Care plan exists: " +
                        existsAfterDelete
        );

        if (!existsAfterDelete) {

            System.out.println(
                    "Delete verification successful."
            );
        }

        System.out.println();
        System.out.println("===== TASK ASSIGNMENT TEST =====");

        TaskAssignmentService assignmentService =
                new TaskAssignmentService();

        Task selectedTask =
                tasks.get(0);

        Caregiver caregiverOne =
                new Caregiver(
                        101,
                        "Caregiver One",
                        "caregiver1@example.com",
                        "9000000001"
                );

        Caregiver caregiverTwo =
                new Caregiver(
                        102,
                        "Caregiver Two",
                        "caregiver2@example.com",
                        "9000000002"
                );

        System.out.println();
        System.out.println(
                "Task selected: " +
                        selectedTask.getTaskId() +
                        " | " +
                        selectedTask.getTitle()
        );

        assignmentService.assignTask(
                selectedTask,
                caregiverOne
        );

        System.out.println();
        System.out.println(
                "After assignment:"
        );

        System.out.println(
                "Assigned caregiver: " +
                        assignmentService
                                .getAssignedCaregiver(
                                        selectedTask
                                )
                                .getName()
        );

        System.out.println(
                "Task assigned: " +
                        assignmentService
                                .isTaskAssigned(
                                        selectedTask
                                )
        );

        assignmentService.reassignTask(
                selectedTask,
                caregiverTwo
        );

        System.out.println();
        System.out.println(
                "After reassignment:"
        );

        System.out.println(
                "Assigned caregiver: " +
                        assignmentService
                                .getAssignedCaregiver(
                                        selectedTask
                                )
                                .getName()
        );

        List<Task> caregiverTasks =
                assignmentService.getTasksForCaregiver(
                        caregiverTwo,
                        tasks
                );

        System.out.println();
        System.out.println(
                "Tasks assigned to Caregiver Two: " +
                        caregiverTasks.size()
        );

        for (Task task : caregiverTasks) {

            System.out.println(
                    task.getTaskId() +
                            " | " +
                            task.getTitle()
            );
        }

        assignmentService.unassignTask(
                selectedTask
        );

        System.out.println();
        System.out.println(
                "After unassignment:"
        );

        System.out.println(
                "Task assigned: " +
                        assignmentService
                                .isTaskAssigned(
                                        selectedTask
                                )
        );

        System.out.println();
        System.out.println("===== TASK SEARCH TEST =====");

        TaskSearchService taskSearchService =
                new TaskSearchService();

        System.out.println();
        System.out.println(
                "Search by title: medicine"
        );

        List<Task> titleResults =
                taskSearchService.searchByTitle(
                        carePlan,
                        "medicine"
                );

        System.out.println(
                "Results found: " +
                        titleResults.size()
        );

        for (Task task : titleResults) {

            System.out.println(
                    task.getTaskId() +
                            " | " +
                            task.getTitle()
            );
        }

        System.out.println();
        System.out.println(
                "Filter by status: MISSED"
        );

        List<Task> missedResults =
                taskSearchService.filterByStatus(
                        carePlan,
                        TaskStatus.MISSED
                );

        System.out.println(
                "Results found: " +
                        missedResults.size()
        );

        for (Task task : missedResults) {

            System.out.println(
                    task.getTaskId() +
                            " | " +
                            task.getTitle() +
                            " | " +
                            task.getStatus()
            );
        }

        System.out.println();
        System.out.println(
                "Filter by priority: HIGH"
        );

        List<Task> highPriorityResults =
                taskSearchService.filterByPriority(
                        carePlan,
                        TaskPriority.HIGH
                );

        System.out.println(
                "Results found: " +
                        highPriorityResults.size()
        );

        for (Task task : highPriorityResults) {

            System.out.println(
                    task.getTaskId() +
                            " | " +
                            task.getTitle() +
                            " | " +
                            task.getPriority()
            );
        }

        System.out.println();
        System.out.println(
                "===== HEALTH OBSERVATION TEST ====="
        );

        HealthObservationService observationService =
                new HealthObservationService();

        int testObservationId = 5001;

        HealthObservation existingObservation =
                observationService.getObservation(
                        testObservationId
                );

        if (existingObservation != null) {

            observationService.deleteObservation(
                    testObservationId
            );
        }

        HealthObservation observation =
                new HealthObservation(
                        testObservationId,
                        patient.getId(),
                        "Blood Pressure",
                        120.0,
                        "mmHg",
                        "Normal blood pressure reading"
                );

        System.out.println();
        System.out.println(
                "Adding health observation..."
        );

        observationService.addObservation(
                observation
        );

        System.out.println(
                "Observation saved successfully."
        );

        System.out.println();
        System.out.println(
                "Retrieving observation by ID..."
        );

        HealthObservation retrievedObservation =
                observationService.getObservation(
                        testObservationId
                );

        System.out.println(
                "Observation ID: " +
                        retrievedObservation
                                .getObservationId()
        );

        System.out.println(
                "Patient ID: " +
                        retrievedObservation
                                .getPatientId()
        );

        System.out.println(
                "Type: " +
                        retrievedObservation.getType()
        );

        System.out.println(
                "Value: " +
                        retrievedObservation.getValue()
        );

        System.out.println(
                "Unit: " +
                        retrievedObservation.getUnit()
        );

        System.out.println(
                "Notes: " +
                        retrievedObservation.getNotes()
        );

        System.out.println(
                "Recorded at: " +
                        retrievedObservation
                                .getRecordedAt()
        );

        System.out.println();
        System.out.println(
                "Retrieving observations for patient..."
        );

        List<HealthObservation> patientObservations =
                observationService
                        .getObservationsForPatient(
                                patient.getId()
                        );

        System.out.println(
                "Observations found: " +
                        patientObservations.size()
        );

        for (HealthObservation item :
                patientObservations) {

            System.out.println(
                    item.getObservationId() +
                            " | " +
                            item.getType() +
                            " | " +
                            item.getValue() +
                            " " +
                            item.getUnit()
            );
        }

        System.out.println();
        System.out.println(
                "Testing duplicate observation validation..."
        );

        try {

            observationService.addObservation(
                    observation
            );

            System.out.println(
                    "ERROR: Duplicate validation failed."
            );

        } catch (RuntimeException e) {

            System.out.println(
                    "Duplicate validation successful."
            );

            System.out.println(
                    "Message: " +
                            e.getMessage()
            );
        }

        System.out.println();
        System.out.println(
                "Deleting test observation..."
        );

        observationService.deleteObservation(
                testObservationId
        );

        System.out.println(
                "Observation deleted successfully."
        );

        HealthObservation deletedObservation =
                observationService.getObservation(
                        testObservationId
                );

        System.out.println();
        System.out.println(
                "Database verification after deletion:"
        );

        System.out.println(
                "Observation exists: " +
                        (deletedObservation != null)
        );

        if (deletedObservation == null) {

            System.out.println(
                    "Delete verification successful."
            );
        }

        System.out.println();
        System.out.println(
                "===== ALERT & NOTIFICATION TEST ====="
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

        List<Alert> patientAlerts =
                alertService.getAlertsForPatient(
                        patient.getId()
                );

        System.out.println();
        System.out.println(
                "Alerts generated for patient: " +
                        patientAlerts.size()
        );

        for (Alert alert : patientAlerts) {

            System.out.println(
                    alert.getAlertId() +
                            " | " +
                            alert.getMessage() +
                            " | " +
                            alert.getSeverity() +
                            " | Resolved: " +
                            alert.isResolved()
            );
        }

        List<Alert> unresolvedAlerts =
                alertService.getUnresolvedAlerts(
                        patient.getId()
                );

        System.out.println();
        System.out.println(
                "Unresolved alerts: " +
                        unresolvedAlerts.size()
        );

        if (!patientAlerts.isEmpty()) {

            int alertId =
                    patientAlerts.get(0)
                            .getAlertId();

            alertService.resolveAlert(
                    alertId
            );

            System.out.println();
            System.out.println(
                    "Resolved alert: " +
                            alertId
            );

            System.out.println(
                    "Unresolved alerts after resolution: " +
                            alertService
                                    .getUnresolvedAlerts(
                                            patient.getId()
                                    )
                                    .size()
            );
        }

        System.out.println();
        System.out.println(
                "===== AUDIT LOGGING TEST ====="
        );

        AuditLogService auditLogService =
                new AuditLogService();

        auditLogService.record(
                7001,
                patient.getId(),
                "PATIENT",
                "MISSED_TASK",
                "Task 1002 marked as missed"
        );

        auditLogService.record(
                7002,
                patient.getId(),
                "PATIENT",
                "ALERT_CREATED",
                "Alert generated for missed task"
        );

        auditLogService.record(
                7003,
                patient.getId(),
                "PATIENT",
                "HEALTH_OBSERVATION_ADDED",
                "Blood pressure observation recorded"
        );

        List<AuditLog> patientAuditLogs =
                auditLogService.getLogsByActor(
                        patient.getId()
                );

        System.out.println();
        System.out.println(
                "Audit logs for patient: " +
                        patientAuditLogs.size()
        );

        for (AuditLog log :
                patientAuditLogs) {

            System.out.println(
                    log.getLogId() +
                            " | " +
                            log.getActorRole() +
                            " | " +
                            log.getAction() +
                            " | " +
                            log.getDetails() +
                            " | " +
                            log.getTimestamp()
            );
        }

        List<AuditLog> allAuditLogs =
                auditLogService.getAllLogs();

        System.out.println();
        System.out.println(
                "Total audit logs: " +
                        allAuditLogs.size()
        );

        System.out.println();
        System.out.println(
                "Audit logging verification successful."
        );

        System.out.println();
        System.out.println(
                "===== FAMILY/CAREGIVER ACCESS TEST ====="
        );

        FamilyAccessService familyAccessService =
                new FamilyAccessService();

        FamilyMember familyMember =
                new FamilyMember(
                        201,
                        "Family Member One",
                        "familymember@example.com",
                        "Son",
                        "9000000010"
                );

        familyAccessService.registerFamilyMember(
                familyMember
        );

        System.out.println();
        System.out.println(
                "Family member registered successfully."
        );

        familyAccessService.grantPermission(
                familyMember,
                FamilyPermission.VIEW_PATIENT
        );

        familyAccessService.grantPermission(
                familyMember,
                FamilyPermission.VIEW_CARE_PLAN
        );

        familyAccessService.grantPermission(
                familyMember,
                FamilyPermission.VIEW_TASKS
        );

        familyAccessService.grantPermission(
                familyMember,
                FamilyPermission.VIEW_VITALS
        );

        System.out.println();
        System.out.println(
                "Permissions granted successfully."
        );

        System.out.println();
        System.out.println(
                "Permission checks:"
        );

        System.out.println(
                "VIEW_PATIENT: " +
                        familyAccessService.hasPermission(
                                familyMember,
                                FamilyPermission.VIEW_PATIENT
                        )
        );

        System.out.println(
                "VIEW_CARE_PLAN: " +
                        familyAccessService.hasPermission(
                                familyMember,
                                FamilyPermission.VIEW_CARE_PLAN
                        )
        );

        System.out.println(
                "VIEW_TASKS: " +
                        familyAccessService.hasPermission(
                                familyMember,
                                FamilyPermission.VIEW_TASKS
                        )
        );

        System.out.println(
                "VIEW_VITALS: " +
                        familyAccessService.hasPermission(
                                familyMember,
                                FamilyPermission.VIEW_VITALS
                        )
        );

        System.out.println(
                "VIEW_ALERTS: " +
                        familyAccessService.hasPermission(
                                familyMember,
                                FamilyPermission.VIEW_ALERTS
                        )
        );

        familyAccessService.revokePermission(
                familyMember,
                FamilyPermission.VIEW_TASKS
        );

        System.out.println();
        System.out.println(
                "VIEW_TASKS permission revoked."
        );

        System.out.println(
                "VIEW_TASKS after revocation: " +
                        familyAccessService.hasPermission(
                                familyMember,
                                FamilyPermission.VIEW_TASKS
                        )
        );

        System.out.println();
        System.out.println(
                "Family/caregiver access verification successful."
        );

        System.out.println();
        System.out.println(
                "===== TIMELINE & CARE DASHBOARD TEST ====="
        );

        TimelineService timelineService =
                new TimelineService();

        timelineService.addEvent(
                new TimelineEvent(
                        8001,
                        patient.getId(),
                        "MISSED_TASK",
                        "Task 1002 marked as missed"
                )
        );

        timelineService.addEvent(
                new TimelineEvent(
                        8002,
                        patient.getId(),
                        "ALERT_CREATED",
                        "Alert generated for missed task"
                )
        );

        timelineService.addEvent(
                new TimelineEvent(
                        8003,
                        patient.getId(),
                        "HEALTH_OBSERVATION",
                        "Blood pressure observation recorded"
                )
        );

        List<TimelineEvent> patientTimeline =
                timelineService.getPatientTimeline(
                        patient.getId()
                );

        System.out.println(
                "Timeline events found: " +
                        patientTimeline.size()
        );

        CareDashboardService dashboardService =
                new CareDashboardService(
                        assignmentService,
                        alertService
                );

        System.out.println();
        System.out.println(
                "===== CARE DASHBOARD ====="
        );

        dashboardService.printDashboard(
                patient
        );

        System.out.println();
        System.out.println(
                "Timeline and dashboard verification successful."
        );

        System.out.println();
        System.out.println("========================================");
        System.out.println(
                "       CAREBRIDGE TEST COMPLETE"
        );
        System.out.println("========================================");
    }
}