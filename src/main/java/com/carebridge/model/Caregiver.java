package com.carebridge.model;

public class Caregiver extends User {

    private String phoneNumber;

    public Caregiver(
            int id,
            String name,
            String email,
            String phoneNumber) {

        super(id, name, email);

        this.phoneNumber = phoneNumber;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    @Override
    public String getRole() {
        return "CAREGIVER";
    }
}