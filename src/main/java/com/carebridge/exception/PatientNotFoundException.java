package com.carebridge.exception;

public class PatientNotFoundException extends RuntimeException {

    public PatientNotFoundException(int patientId) {
        super("Patient not found with ID: " + patientId);
    }
}