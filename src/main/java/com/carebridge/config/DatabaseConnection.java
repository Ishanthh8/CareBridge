package com.carebridge.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String URL =
            "jdbc:mysql://localhost:3306/carebridge"
                    + "?useSSL=false"
                    + "&serverTimezone=UTC"
                    + "&allowPublicKeyRetrieval=true";

    private static final String USER =
            "root";

    /*
     * IMPORTANT:
     * Replace YOUR_MYSQL_PASSWORD with the password
     * you use when running:
     *
     * mysql -u root -p
     */
    private static final String PASSWORD =
            "6116";

    public static Connection getConnection()
            throws SQLException {

        return DriverManager.getConnection(
                URL,
                USER,
                PASSWORD
        );
    }
}