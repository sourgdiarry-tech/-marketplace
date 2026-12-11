package com.marketplace.service;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.marketplace.dao.ProduitDAO;
import com.marketplace.modele.Produit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RechercheServiceTest {
    @Test
    void rechercheParTexteEtFiltres() throws Exception {
        Produit livre = new Produit("Livre Java", "Guide de programmation", 25.0, 3);
        livre.setId(1);
        livre.setCategorieId(2);
        livre.setStock(4);
        Produit indisponible = new Produit("Livre ancien", "Roman", 12.0, 3);
        indisponible.setId(2);
        indisponible.setCategorieId(2);
        indisponible.setStock(0);
        RechercheService service = new RechercheService(new ProduitDAO() {
            @Override
            public List<Produit> listerProduits() {
                return List.of(livre, indisponible);
            }
        });

        List<Produit> resultats = service.rechercherProduits(
                "JAVA", 2, new BigDecimal("20"), new BigDecimal("30"), true);

        assertEquals(List.of(livre), resultats);
    }

    @Test
    void refuseUneFourchetteDePrixIncoherente() {
        RechercheService service = new RechercheService(new ProduitDAO());

        assertThrows(IllegalArgumentException.class, () -> service.rechercherProduits(
                "", null, new BigDecimal("30"), new BigDecimal("20"), false));
    }
}
