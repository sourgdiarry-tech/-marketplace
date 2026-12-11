package com.marketplace.service;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.marketplace.dao.ProduitDAO;
import com.marketplace.modele.Produit;

public class RechercheService {
    private final ProduitDAO produitDAO;

    public RechercheService() {
        this(new ProduitDAO());
    }

    public RechercheService(ProduitDAO produitDAO) {
        this.produitDAO = Objects.requireNonNull(produitDAO, "produitDAO ne peut pas etre null");
    }

    public List<Produit> rechercherProduits(String recherche) throws SQLException {
        return rechercherProduits(recherche, null, null, null, false);
    }

    public List<Produit> rechercherProduits(
            String recherche,
            Integer categorieId,
            BigDecimal prixMinimum,
            BigDecimal prixMaximum,
            boolean disponiblesSeulement) throws SQLException {
        validerFiltres(categorieId, prixMinimum, prixMaximum);

        String terme = recherche == null ? "" : recherche.trim().toLowerCase(Locale.ROOT);
        return produitDAO.listerProduits().stream()
                .filter(produit -> correspondAuTerme(produit, terme))
                .filter(produit -> categorieId == null || produit.getCategorieId() == categorieId)
                .filter(produit -> prixMinimum == null
                        || BigDecimal.valueOf(produit.getPrix()).compareTo(prixMinimum) >= 0)
                .filter(produit -> prixMaximum == null
                        || BigDecimal.valueOf(produit.getPrix()).compareTo(prixMaximum) <= 0)
                .filter(produit -> !disponiblesSeulement || produit.getStock() > 0)
                .toList();
    }

    private boolean correspondAuTerme(Produit produit, String terme) {
        if (terme.isEmpty()) {
            return true;
        }
        String nom = Objects.toString(produit.getNom(), "").toLowerCase(Locale.ROOT);
        String description = Objects.toString(produit.getDescription(), "").toLowerCase(Locale.ROOT);
        return nom.contains(terme) || description.contains(terme);
    }

    private void validerFiltres(Integer categorieId, BigDecimal prixMinimum, BigDecimal prixMaximum) {
        if (categorieId != null && categorieId <= 0) {
            throw new IllegalArgumentException("L'identifiant de categorie doit etre positif");
        }
        if (prixMinimum != null && prixMinimum.signum() < 0
                || prixMaximum != null && prixMaximum.signum() < 0) {
            throw new IllegalArgumentException("Les prix ne peuvent pas etre negatifs");
        }
        if (prixMinimum != null && prixMaximum != null
                && prixMinimum.compareTo(prixMaximum) > 0) {
            throw new IllegalArgumentException("Le prix minimum ne peut pas depasser le prix maximum");
        }
    }
}
