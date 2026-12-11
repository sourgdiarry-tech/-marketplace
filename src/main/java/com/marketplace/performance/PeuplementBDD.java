package com.marketplace.performance;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;

import com.marketplace.dao.Connexion;

public final class PeuplementBDD {
    public static final int PRODUITS_PAR_DEFAUT = 10_000;
    public static final int OFFRES_PAR_PRODUIT_PAR_DEFAUT = 2;
    private static final int MAX_PRODUITS = 10_000;
    private static final int MAX_OFFRES_PAR_PRODUIT = 2;
    private static final int TAILLE_LOT = 500;
    private static final String PREFIXE = "J4BENCH-";

    private PeuplementBDD() {}

    public static void main(String[] args) throws SQLException {
        if (args.length > 0 && "--help".equals(args[0])) {
            afficherAide();
            return;
        }
        if (args.length < 3 || !"--confirm".equals(args[2])) {
            throw new IllegalArgumentException(
                    "Action explicite et --confirm obligatoires. Utilisez --help pour l'aide.");
        }

        String runId = validerRunId(args[1]);
        switch (args[0]) {
            case "seed" -> {
                int nombreProduits = args.length > 3
                        ? Integer.parseInt(args[3]) : PRODUITS_PAR_DEFAUT;
                int offresParProduit = args.length > 4
                        ? Integer.parseInt(args[4]) : OFFRES_PAR_PRODUIT_PAR_DEFAUT;
                if (args.length > 5) {
                    throw new IllegalArgumentException("Trop d'arguments pour l'action seed");
                }
                peupler(runId, nombreProduits, offresParProduit);
                System.out.println("Peuplement termine. run-id=" + runId
                        + ", produits=" + nombreProduits
                        + ", offres=" + (long) nombreProduits * offresParProduit
                        + ", terme-recherche=" + termeRecherche(runId));
            }
            case "cleanup" -> {
                if (args.length > 3) {
                    throw new IllegalArgumentException("Trop d'arguments pour l'action cleanup");
                }
                supprimer(runId);
                System.out.println("Donnees du benchmark supprimees pour run-id=" + runId);
            }
            default -> throw new IllegalArgumentException("Action attendue : seed ou cleanup");
        }
    }

    public static String validerRunId(String runId) {
        if (runId == null || !runId.matches(
                "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")) {
            throw new IllegalArgumentException("Le run-id doit etre un UUID");
        }
        return runId.toLowerCase(Locale.ROOT);
    }

    public static String prefixeProduits(String runId) {
        return PREFIXE + validerRunId(runId) + "-";
    }

    public static String termeRecherche(String runId) {
        String compact = validerRunId(runId).replace("-", "");
        return "J4TARGET" + compact.substring(0, 8).toUpperCase(Locale.ROOT);
    }

    public static void verifierBaseLocale(Connection connection) throws SQLException {
        String url = connection.getMetaData().getURL().toLowerCase(Locale.ROOT);
        String database = connection.getMetaData().getDatabaseProductName();
        boolean hoteLocal = url.contains("://localhost:")
                || url.contains("://127.0.0.1:")
                || url.contains("://[::1]:");
        if (!"MySQL".equalsIgnoreCase(database)
                || !"marketplace".equals(connection.getCatalog())
                || !hoteLocal) {
            throw new SQLException(
                    "Le benchmark est limite a la base locale marketplace");
        }
    }

    private static void peupler(String runId, int nombreProduits, int offresParProduit)
            throws SQLException {
        if (nombreProduits < 1 || nombreProduits > MAX_PRODUITS) {
            throw new IllegalArgumentException("Le nombre de produits doit etre entre 1 et "
                    + MAX_PRODUITS);
        }
        if (offresParProduit < 1 || offresParProduit > MAX_OFFRES_PAR_PRODUIT) {
            throw new IllegalArgumentException("Le nombre d'offres par produit doit etre entre 1 et "
                    + MAX_OFFRES_PAR_PRODUIT);
        }

        String prefixe = prefixeProduits(runId);
        String terme = termeRecherche(runId);
        try (Connection connection = Connexion.getConnection()) {
            verifierBaseLocale(connection);
            connection.setAutoCommit(false);
            try {
                long categorieId = premierId(connection, "categorie");
                long boutiqueId = premiereBoutiqueValidee(connection);
                if (compterProduits(connection, prefixe) != 0) {
                    throw new SQLException("Ce run-id contient deja des produits de benchmark");
                }
                insererProduitsEtOffres(
                        connection, categorieId, boutiqueId, prefixe, terme,
                        nombreProduits, offresParProduit);
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    private static void insererProduitsEtOffres(
            Connection connection,
            long categorieId,
            long boutiqueId,
            String prefixe,
            String terme,
            int nombreProduits,
            int offresParProduit) throws SQLException {
        String sqlProduit = "INSERT INTO produit (categorie_id, nom, description, marque) "
                + "VALUES (?, ?, ?, ?)";
        String sqlOffre = "INSERT INTO offre "
                + "(produit_id, boutique_id, prix, stock_physique, stock_reserve, "
                + "seuil_alerte, etat, actif) VALUES (?, ?, ?, ?, 0, ?, ?, 1)";

        try (PreparedStatement produitStatement = connection.prepareStatement(
                    sqlProduit, Statement.RETURN_GENERATED_KEYS);
                PreparedStatement offreStatement = connection.prepareStatement(sqlOffre)) {
            int offresDansLot = 0;
            for (int numero = 1; numero <= nombreProduits; numero++) {
                boolean ciblee = numero % 10 == 0;
                String nom = prefixe + String.format(Locale.ROOT, "P%05d", numero)
                        + (ciblee ? " " + terme : "");
                String description = "Synthetic J4 performance benchmark item "
                        + numero + (ciblee ? " " + terme : "");

                produitStatement.setLong(1, categorieId);
                produitStatement.setString(2, nom);
                produitStatement.setString(3, description);
                produitStatement.setString(4, "J4BENCH");
                produitStatement.executeUpdate();
                long produitId;
                try (ResultSet keys = produitStatement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Aucun identifiant produit genere");
                    }
                    produitId = keys.getLong(1);
                }

                for (int offre = 0; offre < offresParProduit; offre++) {
                    offreStatement.setLong(1, produitId);
                    offreStatement.setLong(2, boutiqueId);
                    offreStatement.setBigDecimal(3,
                            new BigDecimal("1000.00")
                                    .add(BigDecimal.valueOf((numero % 1000L) + offre * 100L)));
                    offreStatement.setInt(4, 25);
                    offreStatement.setInt(5, 5);
                    offreStatement.setString(6, offre == 0 ? "NEUF" : "OCCASION");
                    offreStatement.addBatch();
                    offresDansLot++;
                    if (offresDansLot == TAILLE_LOT) {
                        offreStatement.executeBatch();
                        offreStatement.clearBatch();
                        offresDansLot = 0;
                    }
                }
            }
            if (offresDansLot > 0) {
                offreStatement.executeBatch();
                offreStatement.clearBatch();
            }
        }
    }

    private static void supprimer(String runId) throws SQLException {
        String pattern = prefixeProduits(runId) + "%";
        try (Connection connection = Connexion.getConnection()) {
            verifierBaseLocale(connection);
            connection.setAutoCommit(false);
            try {
                long nombreProduits = compterProduits(connection, prefixeProduits(runId));
                if (nombreProduits == 0) {
                    throw new SQLException("Aucun produit de benchmark trouve pour ce run-id");
                }
                String sqlOffres = "DELETE o FROM offre o JOIN produit p ON p.id = o.produit_id "
                        + "WHERE p.nom LIKE ?";
                try (PreparedStatement statement = connection.prepareStatement(sqlOffres)) {
                    statement.setString(1, pattern);
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM produit WHERE nom LIKE ?")) {
                    statement.setString(1, pattern);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    private static long premierId(Connection connection, String table) throws SQLException {
        if (!"categorie".equals(table)) {
            throw new IllegalArgumentException("Table non autorisee");
        }
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery("SELECT id FROM " + table + " ORDER BY id LIMIT 1")) {
            if (!result.next()) {
                throw new SQLException("Aucune ligne disponible dans " + table);
            }
            return result.getLong("id");
        }
    }

    private static long premiereBoutiqueValidee(Connection connection) throws SQLException {
        String sql = "SELECT id FROM boutique WHERE statut = 'VALIDEE' ORDER BY id LIMIT 1";
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            if (!result.next()) {
                throw new SQLException("Aucune boutique VALIDEE pour le peuplement J4");
            }
            return result.getLong("id");
        }
    }

    private static long compterProduits(Connection connection, String prefixe) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM produit WHERE nom LIKE ?")) {
            statement.setString(1, prefixe + "%");
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getLong(1);
            }
        }
    }

    private static void rollback(Connection connection, Exception cause) {
        try {
            connection.rollback();
        } catch (SQLException rollbackError) {
            cause.addSuppressed(rollbackError);
        }
    }

    private static void afficherAide() {
        System.out.println("Usage:");
        System.out.println("  PeuplementBDD seed <uuid> --confirm [produits=10000] [offresParProduit=2]");
        System.out.println("  PeuplementBDD cleanup <uuid> --confirm");
    }
}
