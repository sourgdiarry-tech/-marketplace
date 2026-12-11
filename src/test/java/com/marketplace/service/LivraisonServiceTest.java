package com.marketplace.service;

import java.sql.SQLException;

import org.junit.jupiter.api.Test;

import com.marketplace.dao.ExpeditionDAO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LivraisonServiceTest {
    @Test
    void autoriseUneTransitionValide() throws SQLException {
        ExpeditionDAO dao = new FakeExpeditionDAO("PREPAREE");
        LivraisonService service = new LivraisonService(dao);

        service.mettreAJourStatut(7, LivraisonService.Statut.EXPEDIEE, "Pris en charge");

        assertEquals("EXPEDIEE", dao.obtenirDernierStatut(7));
    }

    @Test
    void refuseDePasserDirectementDePrepareeALivree() {
        LivraisonService service = new LivraisonService(new FakeExpeditionDAO("PREPAREE"));

        assertThrows(IllegalArgumentException.class,
                () -> service.mettreAJourStatut(7, LivraisonService.Statut.LIVREE, null));
    }

    private static class FakeExpeditionDAO extends ExpeditionDAO {
        private String statut;

        FakeExpeditionDAO(String statut) {
            this.statut = statut;
        }

        @Override
        public String obtenirDernierStatut(long expeditionId) {
            return statut;
        }

        @Override
        public void ajouterEvenement(
                long expeditionId, String statutAttendu, String nouveauStatut, String commentaire) {
            statut = nouveauStatut;
        }
    }
}
