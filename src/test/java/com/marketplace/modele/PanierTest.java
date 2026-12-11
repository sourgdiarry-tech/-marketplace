package com.marketplace.modele;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PanierTest {

    @Test
    void accumuleLesQuantitesEtCalculeLeTotal() {
        Produit produit = new Produit("Livre", "Description", 25.0, 1);
        produit.setId(7);
        Panier panier = new Panier(1);

        panier.ajouterProduit(produit, 2);

        assertEquals(2, panier.getQuantite(7));
        assertEquals(50.0, panier.getTotal());
    }

    @Test
    void retirerProduitSupprimeSaQuantiteEtSonLigne() {
        Produit produit = new Produit("Livre", "Description", 25.0, 1);
        produit.setId(7);
        Panier panier = new Panier(1);
        panier.ajouterProduit(produit);

        panier.retirerProduit(7);

        assertEquals(0, panier.getProduits().size());
        assertEquals(0, panier.getQuantite(7));
        assertEquals(0.0, panier.getTotal());
    }
}
