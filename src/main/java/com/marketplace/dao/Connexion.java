package com.marketplace.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class Connexion {
    public static Connection getConnection() throws SQLException {
        Properties config = new Properties();
        try (InputStream input = Connexion.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (input == null) {
                throw new SQLException("Le fichier config.properties est introuvable");
            }
            config.load(input);
        } catch (IOException e) {
            throw new SQLException("Impossible de lire config.properties", e);
        }

        String url = config.getProperty("db.url");
        String user = config.getProperty("db.user");
        String password = config.getProperty("db.password");
       if (url == null || url.isBlank()
        || user == null || user.isBlank()
        || password == null || password.isBlank()) {
    throw new SQLException(
        "La configuration de la base de donnees est incomplete");
}
        return DriverManager.getConnection(url, user, password);
    }
}