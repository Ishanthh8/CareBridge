package com.carebridge.repository;

import com.carebridge.config.DatabaseConnection;
import com.carebridge.model.FamilyMember;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FamilyMemberRepository {

    public void save(FamilyMember familyMember) {
        String sql = "INSERT INTO family_members " +
                "(family_member_id, name, email, relationship, phone_number) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, familyMember.getId());
            statement.setString(2, familyMember.getName());
            statement.setString(3, familyMember.getEmail());
            statement.setString(4, familyMember.getRelationship());
            statement.setString(5, familyMember.getPhoneNumber());

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to save family member: "
                            + e.getMessage(), e
            );
        }
    }

    public FamilyMember findById(int familyMemberId) {
        String sql = "SELECT * FROM family_members " +
                "WHERE family_member_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, familyMemberId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    return new FamilyMember(
                            resultSet.getInt("family_member_id"),
                            resultSet.getString("name"),
                            resultSet.getString("email"),
                            resultSet.getString("relationship"),
                            resultSet.getString("phone_number")
                    );
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to retrieve family member: "
                            + e.getMessage(), e
            );
        }

        return null;
    }

    public List<FamilyMember> findAll() {
        String sql = "SELECT * FROM family_members " +
                "ORDER BY family_member_id";

        List<FamilyMember> members = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {

                members.add(
                        new FamilyMember(
                                resultSet.getInt("family_member_id"),
                                resultSet.getString("name"),
                                resultSet.getString("email"),
                                resultSet.getString("relationship"),
                                resultSet.getString("phone_number")
                        )
                );
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to retrieve family members: "
                            + e.getMessage(), e
            );
        }

        return members;
    }

    public boolean existsById(int familyMemberId) {
        return findById(familyMemberId) != null;
    }
}