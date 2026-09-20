package com.carebridge.model;

import java.time.LocalDateTime;

public class HealthObservation {

    private int observationId;
    private int patientId;
    private String type;
    private double value;
    private String unit;
    private String notes;
    private LocalDateTime recordedAt;

    public HealthObservation(
            int observationId,
            int patientId,
            String type,
            double value,
            String unit,
            String notes) {

        this(
                observationId,
                patientId,
                type,
                value,
                unit,
                notes,
                LocalDateTime.now()
        );
    }

    public HealthObservation(
            int observationId,
            int patientId,
            String type,
            double value,
            String unit,
            String notes,
            LocalDateTime recordedAt) {

        this.observationId = observationId;
        this.patientId = patientId;
        this.type = type;
        this.value = value;
        this.unit = unit;
        this.notes = notes;
        this.recordedAt = recordedAt;
    }

    public int getObservationId() {
        return observationId;
    }

    public int getPatientId() {
        return patientId;
    }

    public String getType() {
        return type;
    }

    public double getValue() {
        return value;
    }

    public String getUnit() {
        return unit;
    }

    public String getNotes() {
        return notes;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }
}