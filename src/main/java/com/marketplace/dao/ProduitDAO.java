package com.marketplace.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.marketplace.modele.Produit;

public class ProduitDAO {

    public boolean ajouterProduit(Produit p) {
        try (Connection c = Connexion.getConnection()) {
            if (c == null) {
                throw new java.sql.SQLException("Connexion a la base de donnees indisponible");
            }
            String sql = "INSERT INTO produit "
                    + "(nom, description, prix, stock, vendeur_id, categorie_id) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = c.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, p.getNom());
                ps.setString(2, p.getDescription());
                ps.setDouble(3, p.getPrix());
                ps.setInt(4, p.getStock());
                ps.setInt(5, p.getVendeurId());
                if (p.getCategorieId() > 0) {
                    ps.setInt(6, p.getCategorieId());
                } else {
                    ps.setNull(6, java.sql.Types.INTEGER);
                }
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new java.sql.SQLException("Aucun identifiant produit genere");
                    }
                    p.setId(keys.getInt(1));
                }
                return true;
            }
        } catch (java.sql.SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<Produit> listerProduits() throws SQLException {
        List<Produit> liste = new ArrayList<>();
        try (Connection c = Connexion.getConnection()) {
            if (c == null) {
                throw new SQLException("Connexion a la base de donnees indisponible");
            }
            String sql = "SELECT p.id,p.nom,p.description,p.categorie_id, "
            + "o.prix, o.stock_physique - o.stock_reserve AS stock," 
            + "b.utilisateur_id AS vendeur_id "
            + "FROM produit p "
            + "JOIN offre o ON o.produit_id = p.id AND o.active = 1 "
            + "JOIN boutique b ON b.id = o.boutique_id";
            try (PreparedStatement ps = c.prepareStatement(sql) ;
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Produit p = new Produit();
                    p.setId(rs.getInt("id"));
                    p.setNom(rs.getString("nom"));
                    p.setDescription(rs.getString("description"));
                    p.setPrix(rs.getDouble("prix"));
                    p.setStock(rs.getInt("stock"));
                    p.setVendeurId(rs.getInt("vendeur_id"));
                    p.setCategorieId(rs.getInt("categorie_id"));
                    liste.add(p);
                }
            }
        }
        return liste;
    }
}
