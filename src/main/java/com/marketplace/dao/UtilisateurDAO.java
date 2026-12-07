package com.marketplace.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;

import com.marketplace.modele.Utilisateur;

public class UtilisateurDAO {
    public boolean inscrire(Utilisateur u) {
        try (Connection c = Connexion.getConnection()) {
            String sql = "INSERT INTO utilisateur (nom, email, mot_de_passe) VALUES (?, ?, ?)";
            PreparedStatement ps = c.prepareStatement(sql);
            ps.setString(1, u.getNom());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getMotDePasse());
            ps.executeUpdate();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}