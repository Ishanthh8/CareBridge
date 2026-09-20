package com.carebridge;

import com.carebridge.model.Caregiver;
import com.carebridge.model.Patient;
import com.carebridge.service.PatientService;

public class PatientCaregiverPersistenceTest {

    public static void main(String[] args) {

        System.out.println("=== PATIENT CAREGIVER PERSISTENCE TEST ===");

        PatientService patientService = new PatientService();

        Patient patient = patientService.findPatientById(1);

        Caregiver caregiver = new Caregiver(
                300,
                "Primary Caregiver",
                "caregiver300@gmail.com",
                "9876543210"
        );

        patientService.assignCaregiver(patient, caregiver);

        Patient reloadedPatient =
                patientService.findPatientById(1);

        Caregiver assigned =
                patientService.getAssignedCaregiver(reloadedPatient);

        if (assigned != null &&
                assigned.getId() == caregiver.getId()) {

            System.out.println(
                    "PASS: Caregiver assigned and retrieved from MySQL"
            );

            System.out.println(
                    "Patient: " + reloadedPatient.getName()
            );

            System.out.println(
                    "Caregiver: " + assigned.getName()
            );

            System.out.println(
                    "Caregiver ID: " + assigned.getId()
            );

        } else {
            System.out.println(
                    "FAIL: Caregiver assignment was not persisted"
            );
        }

        patientService.unassignCaregiver(reloadedPatient);

        Patient finalPatient =
                patientService.findPatientById(1);

        Caregiver finalCaregiver =
                patientService.getAssignedCaregiver(finalPatient);

        if (finalCaregiver == null) {
            System.out.println(
                    "PASS: Caregiver unassignment persisted"
            );
        } else {
            System.out.println(
                    "FAIL: Caregiver was not unassigned"
            );
        }

        System.out.println(
                "=== PATIENT CAREGIVER TEST COMPLETE ==="
        );
    }
}