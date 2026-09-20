package com.carebridge.service;

import com.carebridge.model.HealthObservation;
import com.carebridge.repository.HealthObservationRepository;

import java.util.List;

public class HealthObservationService {

    private final HealthObservationRepository repository;

    public HealthObservationService() {
        this.repository = new HealthObservationRepository();
    }

    public void addObservation(
            HealthObservation observation) {

        if (observation == null) {
            throw new RuntimeException(
                    "Health observation cannot be null."
            );
        }

        if (observation.getObservationId() <= 0) {
            throw new RuntimeException(
                    "Observation ID must be greater than 0."
            );
        }

        if (observation.getPatientId() <= 0) {
            throw new RuntimeException(
                    "Patient ID must be greater than 0."
            );
        }

        if (observation.getType() == null ||
                observation.getType().trim().isEmpty()) {

            throw new RuntimeException(
                    "Observation type cannot be empty."
            );
        }

        if (repository.existsById(
                observation.getObservationId())) {

            throw new RuntimeException(
                    "Health observation already exists with ID: " +
                            observation.getObservationId()
            );
        }

        repository.save(observation);
    }

    public HealthObservation getObservation(
            int observationId) {

        if (observationId <= 0) {
            throw new RuntimeException(
                    "Observation ID must be greater than 0."
            );
        }

        return repository.findById(observationId);
    }

    public List<HealthObservation> getObservationsForPatient(
            int patientId) {

        if (patientId <= 0) {
            throw new RuntimeException(
                    "Patient ID must be greater than 0."
            );
        }

        return repository.findByPatientId(patientId);
    }

    public void deleteObservation(
            int observationId) {

        if (observationId <= 0) {
            throw new RuntimeException(
                    "Observation ID must be greater than 0."
            );
        }

        if (!repository.existsById(observationId)) {
            throw new RuntimeException(
                    "Health observation not found with ID: " +
                            observationId
            );
        }

        repository.deleteById(observationId);
    }
}