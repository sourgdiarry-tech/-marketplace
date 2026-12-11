package com.marketplace.dao;

import com.marketplace.modele.Panier;
import com.marketplace.modele.Produit;
import java.sql.*;

public class PanierDAO {

    // Récupère le panier du client, ou le crée s'il n'existe pas
    public Panier getPanierByClient(int clientId) {
        try (Connection conn = Connexion.getConnection()) {
            if (conn == null) {
                throw new SQLException("Connexion a la base de donnees indisponible");
            }
            Panier panier = new Panier(clientId);
            int panierId;

            // 1. Chercher le panier
            String sqlPanier = "SELECT id FROM panier WHERE utilisateur_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlPanier)) {
                ps.setInt(1, clientId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        panierId = rs.getInt("id");
                    } else {
                        // 2. Le créer s'il n'existe pas
                        String sqlCreate = "INSERT INTO panier (utilisateur_id) VALUES (?)";
                        try (PreparedStatement psCreate = conn.prepareStatement(
                                sqlCreate, Statement.RETURN_GENERATED_KEYS)) {
                            psCreate.setInt(1, clientId);
                            psCreate.executeUpdate();
                            try (ResultSet keys = psCreate.getGeneratedKeys()) {
                                if (!keys.next()) {
                                    throw new SQLException("Impossible de creer le panier");
                                }
                                panierId = keys.getInt(1);
                            }
                        }
                    }
                }
            }
            panier.setId(panierId);

            // 3. Charger les produits
            String sqlProduits = "SELECT p.id, p.nom, p.description, p.categorie_id, "
                    + "o.prix, o.stock_physique - o.stock_reserve AS stock, "
                    + "b.utilisateur_id AS vendeur_id, lp.quantite "
                    + "FROM ligne_panier lp "
                    + "JOIN offre o ON o.id = lp.offre_id "
                    + "JOIN produit p ON p.id = o.produit_id "
                    + "JOIN boutique b ON b.id = o.boutique_id "
                    + "WHERE lp.panier_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlProduits)) {
                ps.setInt(1, panierId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Produit p = new Produit();
                        p.setId(rs.getInt("id"));
                        p.setNom(rs.getString("nom"));
                        p.setDescription(rs.getString("description"));
                        p.setPrix(rs.getDouble("prix"));
                        p.setStock(rs.getInt("stock"));
                        p.setVendeurId(rs.getInt("vendeur_id"));
                        p.setCategorieId(rs.getInt("categorie_id"));
                        panier.ajouterProduit(p, rs.getInt("quantite"));
                    }
                }
            }
            return panier;
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Ajoute une unité, avec l'offre disponible la moins chère
    public boolean ajouterProduit(int panierId, int produitId) {
        try (Connection conn = Connexion.getConnection()) {
            if (conn == null) {
                throw new SQLException("Connexion a la base de donnees indisponible");
            }
            int offreId;
            String sqlOffre = "SELECT id FROM offre WHERE produit_id = ? AND active = 1 "
                    + "AND stock_physique - stock_reserve > 0 ORDER BY prix LIMIT 1";
            try (PreparedStatement ps = conn.prepareStatement(sqlOffre)) {
                ps.setInt(1, produitId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return false;
                    }
                    offreId = rs.getInt("id");
                }
            }

            String sqlUpdate = "UPDATE ligne_panier SET quantite = quantite + 1 "
                    + "WHERE panier_id = ? AND offre_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlUpdate)) {
                ps.setInt(1, panierId);
                ps.setInt(2, offreId);
                if (ps.executeUpdate() > 0) {
                    return true;
                }
            }

            String sqlInsert = "INSERT INTO ligne_panier (panier_id, offre_id, quantite) "
                    + "VALUES (?, ?, 1)";
            try (PreparedStatement ps = conn.prepareStatement(sqlInsert)) {
                ps.setInt(1, panierId);
                ps.setInt(2, offreId);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean viderPanier(int panierId) {
        try (Connection conn = Connexion.getConnection()) {
            if (conn == null) {
                throw new SQLException("Connexion a la base de donnees indisponible");
            }
            String sql = "DELETE FROM ligne_panier WHERE panier_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, panierId);
                ps.executeUpdate();
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean retirerProduit(int panierId, int produitId) {
        try (Connection conn = Connexion.getConnection()) {
            if (conn == null) {
                throw new SQLException("Connexion a la base de donnees indisponible");
            }
            String sql = "DELETE FROM ligne_panier WHERE panier_id = ? "
                    + "AND offre_id IN (SELECT id FROM offre WHERE produit_id = ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, panierId);
                ps.setInt(2, produitId);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean modifierQuantite(int panierId, int produitId, int quantite) {
        if (quantite < 1) {
            return retirerProduit(panierId, produitId);
        }
        try (Connection conn = Connexion.getConnection()) {
            if (conn == null) {
                throw new SQLException("Connexion a la base de donnees indisponible");
            }
            String sql = "UPDATE ligne_panier SET quantite = ? WHERE panier_id = ? "
                    + "AND offre_id IN (SELECT id FROM offre WHERE produit_id = ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, quantite);
                ps.setInt(2, panierId);
                ps.setInt(3, produitId);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}