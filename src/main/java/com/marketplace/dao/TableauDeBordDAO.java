package com.marketplace.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class TableauDeBordDAO {
    private static final String PRODUITS_DISPONIBLES =
            "(SELECT COUNT(DISTINCT p.id) FROM produit p "
                    + "JOIN offre o ON o.produit_id = p.id "
                    + "WHERE o.active = 1 AND o.stock_physique > o.stock_reserve)";

    public List<Indicateur> charger(int utilisateurId, String role) throws SQLException {
        try (Connection connection = Connexion.getConnection()) {
            if (connection == null) {
                throw new SQLException("Connexion a la base de donnees indisponible");
            }
            if ("ADMIN".equalsIgnoreCase(role)) {
                return chargerAdmin(connection);
            }
            if ("VENDEUR".equalsIgnoreCase(role)) {
                return chargerVendeur(connection, utilisateurId);
            }
            return chargerClient(connection, utilisateurId);
        }
    }

    private List<Indicateur> chargerAdmin(Connection connection) throws SQLException {
        String sql = "SELECT " + PRODUITS_DISPONIBLES
                + ", (SELECT COUNT(*) FROM utilisateur)"
                + ", (SELECT COUNT(*) FROM commande WHERE statut IN ('EN_ATTENTE', 'PAYEE'))"
                + ", (SELECT COUNT(*) FROM boutique WHERE statut = 'EN_ATTENTE')";
        long[] values = lireValeurs(connection, sql);
        return List.of(
                new Indicateur("Produits disponibles", values[0], "Produits avec une offre en stock"),
                new Indicateur("Comptes utilisateurs", values[1], "Tous les rôles"),
                new Indicateur("Commandes à traiter", values[2], "En attente ou payées"),
                new Indicateur("Boutiques à valider", values[3], "En attente de validation"));
    }

    private List<Indicateur> chargerVendeur(Connection connection, int utilisateurId)
            throws SQLException {
        String sql = "SELECT "
                + "(SELECT COUNT(DISTINCT p.id) FROM produit p "
                + "JOIN offre o ON o.produit_id = p.id "
                + "JOIN boutique b ON b.id = o.boutique_id "
                + "WHERE b.utilisateur_id = ? AND o.active = 1 "
                + "AND o.stock_physique > o.stock_reserve), "
                + "(SELECT COALESCE(SUM(o.stock_physique - o.stock_reserve), 0) "
                + "FROM offre o JOIN boutique b ON b.id = o.boutique_id "
                + "WHERE b.utilisateur_id = ? AND o.active = 1), "
                + "(SELECT COUNT(*) FROM sous_commande sc "
                + "JOIN boutique b ON b.id = sc.boutique_id "
                + "WHERE b.utilisateur_id = ? "
                + "AND sc.statut IN ('EN_ATTENTE', 'PAYEE', 'EN_PREPARATION')), "
                + "(SELECT COUNT(*) FROM offre o JOIN boutique b ON b.id = o.boutique_id "
                + "WHERE b.utilisateur_id = ? AND o.active = 1)";
        long[] values = lireValeurs(connection, sql,
                utilisateurId, utilisateurId, utilisateurId, utilisateurId);
        return List.of(
                new Indicateur("Mes produits", values[0], "Produits disponibles dans ma boutique"),
                new Indicateur("Stock disponible", values[1], "Unités non réservées"),
                new Indicateur("Commandes à traiter", values[2], "Pour ma boutique"),
                new Indicateur("Offres actives", values[3], "Offres publiées"));
    }

    private List<Indicateur> chargerClient(Connection connection, int utilisateurId)
            throws SQLException {
        String sql = "SELECT " + PRODUITS_DISPONIBLES
                + ", (SELECT COUNT(*) FROM commande WHERE utilisateur_id = ?), "
                + "(SELECT COALESCE(SUM(lp.quantite), 0) FROM panier pa "
                + "JOIN ligne_panier lp ON lp.panier_id = pa.id "
                + "WHERE pa.utilisateur_id = ?), "
                + "(SELECT COUNT(*) FROM commande WHERE utilisateur_id = ? "
                + "AND statut IN ('EN_ATTENTE', 'PAYEE'))";
        long[] values = lireValeurs(connection, sql,
                utilisateurId, utilisateurId, utilisateurId);
        return List.of(
                new Indicateur("Produits disponibles", values[0], "À découvrir dans le catalogue"),
                new Indicateur("Mes commandes", values[1], "Commandes passées"),
                new Indicateur("Articles dans mon panier", values[2], "Quantités cumulées"),
                new Indicateur("Commandes en cours", values[3], "En attente ou payées"));
    }

    private long[] lireValeurs(Connection connection, String sql, int... parametres)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parametres.length; i++) {
                statement.setInt(i + 1, parametres[i]);
            }
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Aucun résultat pour les indicateurs du tableau de bord.");
                }
                long[] values = new long[result.getMetaData().getColumnCount()];
                for (int i = 0; i < values.length; i++) {
                    values[i] = result.getLong(i + 1);
                }
                return values;
            }
        }
    }

    public record Indicateur(String titre, long valeur, String description) {
    }
}
