package com.marketplace.dao;

import java.sql.Connection;
import java.sql.DriverManager;

public class Connexion {
    public static Connection getConnection() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/marketplace",
                "root",
                "aaaaaa"
            );
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}