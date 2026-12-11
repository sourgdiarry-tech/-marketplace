package com.marketplace.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class ExpeditionDAO {
    public record Evenement(String statut, Timestamp dateEvenement, String commentaire) {}

    public long creerExpedition(long sousCommandeId, String transporteur, String numeroSuivi)
            throws SQLException {
        try (Connection connection = Connexion.getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                verrouillerEtValiderSousCommande(connection, sousCommandeId);
                long expeditionId;
                String sqlExpedition = "INSERT INTO expedition "
                        + "(sous_commande_id, transporteur, numero_suivi) VALUES (?, ?, ?)";
                try (PreparedStatement statement = connection.prepareStatement(
                        sqlExpedition, Statement.RETURN_GENERATED_KEYS)) {
                    statement.setLong(1, sousCommandeId);
                    statement.setString(2, transporteur);
                    statement.setString(3, numeroSuivi);
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Aucun identifiant d'expedition genere");
                        }
                        expeditionId = keys.getLong(1);
                    }
                }

                insererEvenement(connection, expeditionId, "PREPAREE", "Expedition creee");
                mettreAJourSousCommande(connection, expeditionId, "PREPAREE");
                connection.commit();
                return expeditionId;
            } catch (SQLException e) {
                rollback(connection, e);
                throw e;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        }
    }

    public String obtenirDernierStatut(long expeditionId) throws SQLException {
        String sql = "SELECT statut FROM evenement_suivi WHERE expedition_id = ? "
                + "ORDER BY date_evenement DESC, id DESC LIMIT 1";
        try (Connection connection = Connexion.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, expeditionId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getString("statut") : null;
            }
        }
    }

    public void ajouterEvenement(
            long expeditionId, String statutAttendu, String nouveauStatut, String commentaire)
            throws SQLException {
        try (Connection connection = Connexion.getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                verrouillerExpedition(connection, expeditionId);
                String statutActuel = obtenirDernierStatut(connection, expeditionId);
                if (!statutAttendu.equals(statutActuel)) {
                    throw new SQLException("Le statut de livraison a change; rechargez le suivi");
                }

                insererEvenement(connection, expeditionId, nouveauStatut, commentaire);
                mettreAJourSousCommande(connection, expeditionId, nouveauStatut);
                connection.commit();
            } catch (SQLException e) {
                rollback(connection, e);
                throw e;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        }
    }

    public List<Evenement> listerEvenements(long expeditionId) throws SQLException {
        String sql = "SELECT statut, date_evenement, commentaire FROM evenement_suivi "
                + "WHERE expedition_id = ? ORDER BY date_evenement, id";
        List<Evenement> evenements = new ArrayList<>();
        try (Connection connection = Connexion.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, expeditionId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    evenements.add(new Evenement(
                            result.getString("statut"),
                            result.getTimestamp("date_evenement"),
                            result.getString("commentaire")));
                }
            }
        }
        return evenements;
    }

    private void verrouillerExpedition(Connection connection, long expeditionId) throws SQLException {
        String sql = "SELECT id FROM expedition WHERE id = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, expeditionId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Expedition introuvable : " + expeditionId);
                }
            }
        }
    }

    private void verrouillerEtValiderSousCommande(Connection connection, long sousCommandeId)
            throws SQLException {
        String sql = "SELECT statut FROM sous_commande WHERE id = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, sousCommandeId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Sous-commande introuvable : " + sousCommandeId);
                }
                String statut = result.getString("statut");
                if (!"PAYEE".equals(statut) && !"EN_PREPARATION".equals(statut)) {
                    throw new SQLException("La sous-commande doit etre payee avant expedition");
                }
            }
        }
    }

    private String obtenirDernierStatut(Connection connection, long expeditionId) throws SQLException {
        String sql = "SELECT statut FROM evenement_suivi WHERE expedition_id = ? "
                + "ORDER BY date_evenement DESC, id DESC LIMIT 1";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, expeditionId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getString("statut") : null;
            }
        }
    }

    private void insererEvenement(
            Connection connection, long expeditionId, String statut, String commentaire)
            throws SQLException {
        String sql = "INSERT INTO evenement_suivi (expedition_id, statut, commentaire) "
                + "VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, expeditionId);
            statement.setString(2, statut);
            statement.setString(3, commentaire);
            statement.executeUpdate();
        }
    }

    private void mettreAJourSousCommande(
            Connection connection, long expeditionId, String statutLivraison) throws SQLException {
        String nouveauStatut;
        if ("PREPAREE".equals(statutLivraison)) {
            nouveauStatut = "EN_PREPARATION";
        } else if ("EXPEDIEE".equals(statutLivraison) || "EN_TRANSIT".equals(statutLivraison)) {
            nouveauStatut = "EXPEDIEE";
        } else if ("LIVREE".equals(statutLivraison)) {
            nouveauStatut = "LIVREE";
        } else {
            return;
        }

        String sql = "UPDATE sous_commande s JOIN expedition e "
                + "ON e.sous_commande_id = s.id SET s.statut = ? WHERE e.id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, nouveauStatut);
            statement.setLong(2, expeditionId);
            statement.executeUpdate();
        }
    }

    private void rollback(Connection connection, SQLException cause) {
        try {
            connection.rollback();
        } catch (SQLException rollbackError) {
            cause.addSuppressed(rollbackError);
        }
    }
}
