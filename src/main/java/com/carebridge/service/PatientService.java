package com.carebridge.service;

import com.carebridge.exception.PatientNotFoundException;
import com.carebridge.model.Caregiver;
import com.carebridge.model.Patient;
import com.carebridge.repository.PatientRepository;
import com.carebridge.validation.ValidationService;

import java.util.List;

public class PatientService {

    private PatientRepository patientRepository;
    private ValidationService validationService;

    public PatientService() {

        patientRepository = new PatientRepository();
        validationService = new ValidationService();
    }

    public void addPatient(Patient patient) {

        validationService.validateName(
                patient.getName()
        );

        validationService.validateEmail(
                patient.getEmail()
        );

        validationService.validatePhone(
                patient.getEmergencyContact()
        );

        patientRepository.save(patient);
    }

    public List<Patient> getAllPatients() {

        return patientRepository.findAll();
    }

    public Patient findPatientById(int id) {

        Patient patient =
                patientRepository.findById(id);

        if (patient == null) {
            throw new PatientNotFoundException(id);
        }

        return patient;
    }

    public void deletePatient(int id) {

        findPatientById(id);

        patientRepository.deleteById(id);
    }

    public void assignCaregiver(
            Patient patient,
            Caregiver caregiver) {

        findPatientById(patient.getId());

        patientRepository.assignCaregiver(
                patient.getId(),
                caregiver
        );

        patient.setCaregiver(caregiver);
    }

    public void unassignCaregiver(Patient patient) {

        findPatientById(patient.getId());

        patientRepository.unassignCaregiver(
                patient.getId()
        );

        patient.setCaregiver(null);
    }

    public Caregiver getAssignedCaregiver(Patient patient) {

        findPatientById(patient.getId());

        Caregiver caregiver =
                patientRepository.getAssignedCaregiver(
                        patient.getId()
                );

        patient.setCaregiver(caregiver);

        return caregiver;
    }

    public boolean isCaregiverAssigned(Patient patient) {

        return getAssignedCaregiver(patient) != null;
    }

    public Patient getPatientById(int i) {
        return findPatientById(i);
    }
}