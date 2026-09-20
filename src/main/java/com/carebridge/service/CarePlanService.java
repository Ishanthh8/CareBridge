package com.carebridge.service;
import com.carebridge.validation.ValidationService;
import com.carebridge.exception.ValidationException;
import com.carebridge.model.CarePlan;
import com.carebridge.repository.CarePlanRepository;

public class CarePlanService {

    private final CarePlanRepository carePlanRepository;
    private final ValidationService validationService;

    public CarePlanService() {

        this.carePlanRepository =
                new CarePlanRepository();

        this.validationService =
                new ValidationService();
    }

    public CarePlanService(
            CarePlanRepository carePlanRepository,
            ValidationService validationService) {

        this.carePlanRepository =
                carePlanRepository;

        this.validationService =
                validationService;
    }


    // =========================================================
    // CREATE CARE PLAN
    // =========================================================

    public void createCarePlan(
            int carePlanId,
            String planName,
            String description) {

        validationService.validateId(
                carePlanId,
                "Care plan ID"
        );

        validationService.validateRequired(
                planName,
                "Care plan name"
        );

        validationService.validateRequired(
                description,
                "Care plan description"
        );

        if (carePlanRepository.existsById(
                carePlanId)) {

            throw new ValidationException(
                    "Care plan already exists with ID: "
                            + carePlanId
            );
        }

        CarePlan carePlan =
                new CarePlan(
                        carePlanId,
                        planName,
                        description
                );

        carePlanRepository.save(
                carePlan
        );
    }


    // =========================================================
    // GET CARE PLAN
    // =========================================================

    public CarePlan getCarePlan(
            int carePlanId) {

        validationService.validateId(
                carePlanId,
                "Care plan ID"
        );

        CarePlan carePlan =
                carePlanRepository.findById(
                        carePlanId
                );

        if (carePlan == null) {

            throw new ValidationException(
                    "Care plan not found with ID: "
                            + carePlanId
            );
        }

        return carePlan;
    }


    // =========================================================
    // DELETE CARE PLAN
    // =========================================================

    public void deleteCarePlan(
            int carePlanId) {

        validationService.validateId(
                carePlanId,
                "Care plan ID"
        );

        if (!carePlanRepository.existsById(
                carePlanId)) {

            throw new ValidationException(
                    "Care plan not found with ID: "
                            + carePlanId
            );
        }

        carePlanRepository.deleteById(
                carePlanId
        );
    }
}