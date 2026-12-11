package com.marketplace.service;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import com.marketplace.dao.ExpeditionDAO;

public class LivraisonService {
    public enum Statut {
        PREPAREE,
        EXPEDIEE,
        EN_TRANSIT,
        LIVREE,
        ECHEC
    }

    public record EvenementSuivi(Statut statut, LocalDateTime date, String commentaire) {}

    private final ExpeditionDAO expeditionDAO;

    public LivraisonService() {
        this(new ExpeditionDAO());
    }

    public LivraisonService(ExpeditionDAO expeditionDAO) {
        this.expeditionDAO = Objects.requireNonNull(expeditionDAO, "expeditionDAO ne peut pas etre null");
    }

    public long creerExpedition(long sousCommandeId, String transporteur, String numeroSuivi)
            throws SQLException {
        if (sousCommandeId <= 0) {
            throw new IllegalArgumentException("L'identifiant de sous-commande doit etre positif");
        }
        validerTexte(transporteur, "Le transporteur", 100);
        validerTexte(numeroSuivi, "Le numero de suivi", 100);
        return expeditionDAO.creerExpedition(
                sousCommandeId, transporteur.trim(), numeroSuivi.trim());
    }

    public Statut obtenirStatut(long expeditionId) throws SQLException {
        validerExpeditionId(expeditionId);
        String statut = expeditionDAO.obtenirDernierStatut(expeditionId);
        if (statut == null) {
            throw new SQLException("Aucun suivi trouve pour l'expedition " + expeditionId);
        }
        return Statut.valueOf(statut);
    }

    public void mettreAJourStatut(long expeditionId, Statut nouveauStatut, String commentaire)
            throws SQLException {
        validerExpeditionId(expeditionId);
        Objects.requireNonNull(nouveauStatut, "Le nouveau statut ne peut pas etre null");
        if (commentaire != null && commentaire.length() > 255) {
            throw new IllegalArgumentException("Le commentaire ne peut pas depasser 255 caracteres");
        }

        Statut statutActuel = obtenirStatut(expeditionId);
        if (!transitionAutorisee(statutActuel, nouveauStatut)) {
            throw new IllegalArgumentException(
                    "Transition de livraison non autorisee : " + statutActuel + " -> " + nouveauStatut);
        }
        expeditionDAO.ajouterEvenement(
                expeditionId,
                statutActuel.name(),
                nouveauStatut.name(),
                commentaire == null || commentaire.isBlank() ? null : commentaire.trim());
    }

    public List<EvenementSuivi> consulterHistorique(long expeditionId) throws SQLException {
        validerExpeditionId(expeditionId);
        return expeditionDAO.listerEvenements(expeditionId).stream()
                .map(evenement -> new EvenementSuivi(
                        Statut.valueOf(evenement.statut()),
                        evenement.dateEvenement().toLocalDateTime(),
                        evenement.commentaire()))
                .toList();
    }

    private boolean transitionAutorisee(Statut actuel, Statut suivant) {
        return switch (actuel) {
            case PREPAREE -> suivant == Statut.EXPEDIEE || suivant == Statut.ECHEC;
            case EXPEDIEE -> suivant == Statut.EN_TRANSIT
                    || suivant == Statut.LIVREE || suivant == Statut.ECHEC;
            case EN_TRANSIT -> suivant == Statut.LIVREE || suivant == Statut.ECHEC;
            case LIVREE, ECHEC -> false;
        };
    }

    private void validerExpeditionId(long expeditionId) {
        if (expeditionId <= 0) {
            throw new IllegalArgumentException("L'identifiant d'expedition doit etre positif");
        }
    }

    private void validerTexte(String valeur, String nomChamp, int longueurMax) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException(nomChamp + " est obligatoire");
        }
        if (valeur.trim().length() > longueurMax) {
            throw new IllegalArgumentException(nomChamp + " ne peut pas depasser "
                    + longueurMax + " caracteres");
        }
    }
}
