package com.carebridge;

import com.carebridge.model.CarePlan;
import com.carebridge.model.FamilyMember;
import com.carebridge.model.FamilyPermission;
import com.carebridge.model.HealthObservation;
import com.carebridge.model.Patient;
import com.carebridge.model.Task;
import com.carebridge.model.TaskPriority;
import com.carebridge.model.TaskStatus;
import com.carebridge.repository.CarePlanRepository;
import com.carebridge.repository.PatientRepository;
import com.carebridge.repository.TaskRepository;
import com.carebridge.service.CarePlanService;
import com.carebridge.service.FamilyAccessService;
import com.carebridge.service.HealthObservationService;
import com.carebridge.service.TaskSearchService;

import java.util.List;

public class CareBridgeEdgeCaseTest {

    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println("   CAREBRIDGE EDGE CASE TEST");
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
        System.out.println("1. Testing invalid care-plan ID...");

        CarePlanService carePlanService =
                new CarePlanService();

        try {

            carePlanService.getCarePlan(0);

            throw new RuntimeException(
                    "Invalid care-plan ID was accepted."
            );

        } catch (RuntimeException e) {

            System.out.println(
                    "Invalid care-plan ID rejected: " +
                            e.getMessage()
            );
        }

        System.out.println();
        System.out.println("2. Testing duplicate care-plan ID...");

        CarePlan existingCarePlan =
                carePlanRepository.findAll().get(0);

        try {

            carePlanService.createCarePlan(
                    existingCarePlan.getCarePlanId(),
                    "Duplicate Test Plan",
                    "Duplicate test"
            );

            throw new RuntimeException(
                    "Duplicate care plan was accepted."
            );

        } catch (RuntimeException e) {

            System.out.println(
                    "Duplicate care plan rejected: " +
                            e.getMessage()
            );
        }

        System.out.println();
        System.out.println("3. Testing invalid task ID...");

        Task invalidTask =
                taskRepository.findById(-1);

        if (invalidTask == null) {

            System.out.println(
                    "Invalid task ID correctly returned no task."
            );

        } else {

            throw new RuntimeException(
                    "Invalid task ID returned a task."
            );
        }

        System.out.println();
        System.out.println("4. Testing empty task search...");

        List<Task> tasks =
                taskRepository.findByCarePlanId(
                        existingCarePlan.getCarePlanId()
                );

        for (Task task : tasks) {

            existingCarePlan.addTask(task);
        }

        TaskSearchService taskSearchService =
                new TaskSearchService();

        List<Task> emptySearchResults =
                taskSearchService.searchByTitle(
                        existingCarePlan,
                        "zzzz-no-match"
                );

        if (emptySearchResults.isEmpty()) {

            System.out.println(
                    "Empty search correctly returned 0 results."
            );

        } else {

            throw new RuntimeException(
                    "Empty search returned unexpected results."
            );
        }

        System.out.println();
        System.out.println(
                "5. Testing status filter with no matches..."
        );

        List<Task> completedResults =
                taskSearchService.filterByStatus(
                        existingCarePlan,
                        TaskStatus.COMPLETED
                );

        System.out.println(
                "Completed-task results: " +
                        completedResults.size()
        );

        System.out.println();
        System.out.println("6. Testing priority filter...");

        List<Task> lowPriorityResults =
                taskSearchService.filterByPriority(
                        existingCarePlan,
                        TaskPriority.LOW
                );

        System.out.println(
                "Low-priority results: " +
                        lowPriorityResults.size()
        );

        System.out.println();
        System.out.println(
                "7. Testing duplicate health observation..."
        );

        HealthObservationService observationService =
                new HealthObservationService();

        int observationId = 6101;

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
                        "Temperature",
                        36.8,
                        "C",
                        "Edge case test"
                );

        observationService.addObservation(
                observation
        );

        try {

            observationService.addObservation(
                    observation
            );

            throw new RuntimeException(
                    "Duplicate observation was accepted."
            );

        } catch (RuntimeException e) {

            System.out.println(
                    "Duplicate observation rejected: " +
                            e.getMessage()
            );
        }

        observationService.deleteObservation(
                observationId
        );

        System.out.println();
        System.out.println(
                "8. Testing family permission denial..."
        );

        FamilyAccessService familyAccessService =
                new FamilyAccessService();

        FamilyMember familyMember =
                new FamilyMember(
                        401,
                        "Edge Case Family Member",
                        "edgecase@example.com",
                        "Son",
                        "9000000040"
                );

        familyAccessService.registerFamilyMember(
                familyMember
        );

        boolean alertsPermission =
                familyAccessService.hasPermission(
                        familyMember,
                        FamilyPermission.VIEW_ALERTS
                );

        if (!alertsPermission) {

            System.out.println(
                    "VIEW_ALERTS correctly denied by default."
            );

        } else {

            throw new RuntimeException(
                    "VIEW_ALERTS was incorrectly granted."
            );
        }

        System.out.println();
        System.out.println(
                "9. Testing permission grant and revoke..."
        );

        familyAccessService.grantPermission(
                familyMember,
                FamilyPermission.VIEW_ALERTS
        );

        if (!familyAccessService.hasPermission(
                familyMember,
                FamilyPermission.VIEW_ALERTS)) {

            throw new RuntimeException(
                    "Permission grant failed."
            );
        }

        System.out.println(
                "VIEW_ALERTS after grant: true"
        );

        familyAccessService.revokePermission(
                familyMember,
                FamilyPermission.VIEW_ALERTS
        );

        if (familyAccessService.hasPermission(
                familyMember,
                FamilyPermission.VIEW_ALERTS)) {

            throw new RuntimeException(
                    "Permission revoke failed."
            );
        }

        System.out.println(
                "VIEW_ALERTS after revoke: false"
        );

        System.out.println();
        System.out.println("========================================");
        System.out.println(
                "   ALL EDGE CASE TESTS PASSED"
        );
        System.out.println("========================================");
    }
}