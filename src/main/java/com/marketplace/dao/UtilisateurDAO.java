package com.marketplace.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import com.marketplace.dao.Connexion;
import com.marketplace.modele.Utilisateur;
@SuppressWarnings("unused")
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
    public Utilisateur trouverParEmail(String email) {
    String sql = "SELECT * FROM utilisateur WHERE email = ?";
   try (Connection conn = Connexion.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql)) {
        stmt.setString(1, email);
        ResultSet rs = stmt.executeQuery();
        if (rs.next()) {
            Utilisateur u = new Utilisateur();
            u.setId(rs.getInt("id"));
            u.setNom(rs.getString("nom"));
            u.setEmail(rs.getString("email"));
            u.setMotDePasse(rs.getString("mot_de_passe"));
            u.setRole(rs.getString("role"));
            return u;
        }
    } catch (Exception e) {
        e.printStackTrace();
    }
    return null;
}
}