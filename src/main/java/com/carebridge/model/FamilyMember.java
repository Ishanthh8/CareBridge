package com.carebridge.model;

public class FamilyMember extends User {

    private String relationship;
    private String phoneNumber;

    public FamilyMember(
            int id,
            String name,
            String email,
            String relationship,
            String phoneNumber) {

        super(id, name, email);

        this.relationship = relationship;
        this.phoneNumber = phoneNumber;
    }

    public String getRelationship() {
        return relationship;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    @Override
    public String getRole() {
        return "FAMILY_MEMBER";
    }
}