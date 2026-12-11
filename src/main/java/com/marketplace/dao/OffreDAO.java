package com.marketplace.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class OffreDAO {

    public boolean proposerOffre(int idProduit, int idAcheteur, int prixPropose) {

        String sql = "INSERT INTO offre (id_produit, id_acheteur, prix_propose, statut) VALUES (?, ?, ?, 'en_attente')";

        try (Connection conn = Connexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProduit);
            ps.setInt(2, idAcheteur);
            ps.setInt(3, prixPropose);

            int resultat = ps.executeUpdate();
            return resultat > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}