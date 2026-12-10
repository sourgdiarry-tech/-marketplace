package com.marketplace.dao;
import java.sql.Connection;
import java.sql.PreparedStatement;
public class OffreDAO {
        public void proposerOffre(int idProduit, int idAcheteur, int prixPropose) {
        String sql = "INSERT INTO offre (id_produit, id_acheteur, prix_propose, statut) VALUES (?, ?, ?, 'en_attente')";
        try {
            Connection conn = Connexion.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, idProduit);
            ps.setInt(2, idAcheteur);
            ps.setInt(3, prixPropose);
            ps.executeUpdate();
            System.out.println("Offre envoyée !");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
