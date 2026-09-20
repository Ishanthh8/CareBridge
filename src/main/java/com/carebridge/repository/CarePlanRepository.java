package com.carebridge.repository;

import com.carebridge.config.DatabaseConnection;
import com.carebridge.model.CarePlan;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CarePlanRepository {

    public void save(CarePlan carePlan) {

        String sql =
                "INSERT INTO care_plans "
                        + "(care_plan_id, plan_name, description) "
                        + "VALUES (?, ?, ?)";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    carePlan.getCarePlanId()
            );

            statement.setString(
                    2,
                    carePlan.getPlanName()
            );

            statement.setString(
                    3,
                    carePlan.getDescription()
            );

            statement.executeUpdate();

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to save care plan: "
                            + e.getMessage(),
                    e
            );
        }
    }


    public List<CarePlan> findAll() {

        List<CarePlan> carePlans =
                new ArrayList<>();

        String sql =
                "SELECT care_plan_id, plan_name, description "
                        + "FROM care_plans "
                        + "ORDER BY care_plan_id";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet resultSet =
                        statement.executeQuery()
        ) {

            while (resultSet.next()) {

                carePlans.add(
                        mapCarePlan(resultSet)
                );
            }

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to retrieve care plans: "
                            + e.getMessage(),
                    e
            );
        }

        return carePlans;
    }


    public CarePlan findById(int id) {

        String sql =
                "SELECT care_plan_id, plan_name, description "
                        + "FROM care_plans "
                        + "WHERE care_plan_id = ?";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    id
            );

            try (
                    ResultSet resultSet =
                            statement.executeQuery()
            ) {

                if (resultSet.next()) {

                    return mapCarePlan(
                            resultSet
                    );
                }
            }

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to find care plan: "
                            + e.getMessage(),
                    e
            );
        }

        return null;
    }


    public boolean existsById(int id) {

        String sql =
                "SELECT COUNT(*) "
                        + "FROM care_plans "
                        + "WHERE care_plan_id = ?";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    id
            );

            try (
                    ResultSet resultSet =
                            statement.executeQuery()
            ) {

                if (resultSet.next()) {

                    return resultSet.getInt(1) > 0;
                }
            }

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to check care plan: "
                            + e.getMessage(),
                    e
            );
        }

        return false;
    }


    public void deleteById(int id) {

        String sql =
                "DELETE FROM care_plans "
                        + "WHERE care_plan_id = ?";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(
                    1,
                    id
            );

            statement.executeUpdate();

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to delete care plan: "
                            + e.getMessage(),
                    e
            );
        }
    }


    private CarePlan mapCarePlan(
            ResultSet resultSet)
            throws SQLException {

        int id =
                resultSet.getInt(
                        "care_plan_id"
                );

        String name =
                resultSet.getString(
                        "plan_name"
                );

        String description =
                resultSet.getString(
                        "description"
                );

        return new CarePlan(
                id,
                name,
                description
        );
    }
}