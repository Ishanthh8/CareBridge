package com.carebridge.repository;

import com.carebridge.config.DatabaseConnection;
import com.carebridge.model.FamilyPermission;

import java.sql.*;
import java.util.HashSet;
import java.util.Set;

public class FamilyPermissionRepository {

    public void grant(
            int familyMemberId,
            FamilyPermission permission) {

        String sql = "INSERT IGNORE INTO family_permissions " +
                "(family_member_id, permission) VALUES (?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, familyMemberId);
            statement.setString(2, permission.name());

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to grant permission: "
                            + e.getMessage(), e
            );
        }
    }

    public void revoke(
            int familyMemberId,
            FamilyPermission permission) {

        String sql = "DELETE FROM family_permissions " +
                "WHERE family_member_id = ? AND permission = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, familyMemberId);
            statement.setString(2, permission.name());

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to revoke permission: "
                            + e.getMessage(), e
            );
        }
    }

    public boolean hasPermission(
            int familyMemberId,
            FamilyPermission permission) {

        String sql = "SELECT COUNT(*) FROM family_permissions " +
                "WHERE family_member_id = ? AND permission = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, familyMemberId);
            statement.setString(2, permission.name());

            try (ResultSet resultSet = statement.executeQuery()) {

                resultSet.next();

                return resultSet.getInt(1) > 0;
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to check permission: "
                            + e.getMessage(), e
            );
        }
    }

    public Set<FamilyPermission> findPermissions(
            int familyMemberId) {

        String sql = "SELECT permission FROM family_permissions " +
                "WHERE family_member_id = ?";

        Set<FamilyPermission> permissions =
                new HashSet<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, familyMemberId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {

                    permissions.add(
                            FamilyPermission.valueOf(
                                    resultSet.getString("permission")
                            )
                    );
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to retrieve permissions: "
                            + e.getMessage(), e
            );
        }

        return permissions;
    }
}