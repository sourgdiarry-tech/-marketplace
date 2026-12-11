package com.marketplace.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.marketplace.modele.Utilisateur;

public class UtilisateurDAO {
    public boolean inscrire(Utilisateur u) {
        if (u == null
                || u.getNom() == null || u.getNom().trim().isEmpty()
                || u.getEmail() == null || u.getEmail().trim().isEmpty()
                || u.getMotDePasse() == null || u.getMotDePasse().trim().isEmpty()) {
            return false;
        }

        String role = u.getRole();
        if (role == null || role.trim().isEmpty()) {
            role = "CLIENT";
        } else {
            role = role.trim().toUpperCase();
        }

        if (!role.equals("CLIENT") && !role.equals("VENDEUR") && !role.equals("ADMIN")) {
            return false;
        }

        String sql = "INSERT INTO utilisateur (nom, email, mot_de_passe, role) "
                + "VALUES (?, ?, ?, ?)";

        try (Connection c = Connexion.getConnection();
                PreparedStatement ps = c.prepareStatement(sql,
                        java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getNom().trim());
            ps.setString(2, u.getEmail().trim());
            ps.setString(3, u.getMotDePasse());
            ps.setString(4, role);

            if (ps.executeUpdate() > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        u.setId(keys.getInt(1));
                    }
                }
                u.setRole(role);
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public Utilisateur trouverParEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return null;
        }

        String sql = "SELECT id, nom, email, mot_de_passe, role "
                + "FROM utilisateur WHERE email = ?";

        try (Connection conn = Connexion.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Utilisateur u = new Utilisateur();
                    u.setId(rs.getInt("id"));
                    u.setNom(rs.getString("nom"));
                    u.setEmail(rs.getString("email"));
                    u.setMotDePasse(rs.getString("mot_de_passe"));
                    u.setRole(rs.getString("role"));
                    return u;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
}