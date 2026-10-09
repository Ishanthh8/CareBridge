package com.carebridge.model;

public class Patient extends User {

    private String phoneNumber;
    private String dateOfBirth;
    private String emergencyContact;
    private CarePlan carePlan;
    private Caregiver caregiver;
    private FamilyMember familyMember;

    public Patient(
            int id,
            String name,
            String email,
            String dateOfBirth,
            String emergencyContact) {

        super(id, name, email);

        this.dateOfBirth = dateOfBirth;
        this.emergencyContact = emergencyContact;
    }

    /*
     * Constructor with patient phone number.
     */
    public Patient(
            int id,
            String name,
            String email,
            String phoneNumber,
            String dateOfBirth,
            String emergencyContact) {

        super(id, name, email);

        this.phoneNumber = phoneNumber;
        this.dateOfBirth = dateOfBirth;
        this.emergencyContact = emergencyContact;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getDateOfBirth() {
        return dateOfBirth;
    }

    public String getEmergencyContact() {
        return emergencyContact;
    }

    public CarePlan getCarePlan() {
        return carePlan;
    }

    public void setCarePlan(CarePlan carePlan) {
        this.carePlan = carePlan;
    }

    public Caregiver getCaregiver() {
        return caregiver;
    }

    public void setCaregiver(Caregiver caregiver) {
        this.caregiver = caregiver;
    }

    public FamilyMember getFamilyMember() {
        return familyMember;
    }

    public void setFamilyMember(FamilyMember familyMember) {
        this.familyMember = familyMember;
    }

    @Override
    public String getRole() {
        return "PATIENT";
    }
}