package com.carebridge.service;

import com.carebridge.model.FamilyMember;
import com.carebridge.model.FamilyPermission;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class FamilyAccessService {

    private Map<Integer, Set<FamilyPermission>>
            permissions = new HashMap<>();

    public void registerFamilyMember(
            FamilyMember familyMember) {

        permissions.putIfAbsent(
                familyMember.getId(),
                new HashSet<>()
        );
    }

    public void grantPermission(
            FamilyMember familyMember,
            FamilyPermission permission) {

        registerFamilyMember(familyMember);

        permissions
                .get(familyMember.getId())
                .add(permission);
    }

    public void revokePermission(
            FamilyMember familyMember,
            FamilyPermission permission) {

        if (permissions.containsKey(
                familyMember.getId())) {

            permissions
                    .get(familyMember.getId())
                    .remove(permission);
        }
    }

    public boolean hasPermission(
            FamilyMember familyMember,
            FamilyPermission permission) {

        return permissions.containsKey(
                familyMember.getId())
                && permissions
                .get(familyMember.getId())
                .contains(permission);
    }
}