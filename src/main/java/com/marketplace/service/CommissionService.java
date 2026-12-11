
package com.marketplace.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public class CommissionService {

    private static final BigDecimal TAUX_DEFAUT =
            new BigDecimal("0.10");

    private static final BigDecimal TAUX_MAXIMUM =
            BigDecimal.ONE;

    private static final int ECHELLE_MONETAIRE = 2;

    // RG-08 : choix du taux de commission
    public BigDecimal determinerTaux(
            BigDecimal tauxVendeur,
            BigDecimal tauxCategorie) {

        if (tauxVendeur != null) {
            validerTaux(tauxVendeur);
            return tauxVendeur;
        }

        if (tauxCategorie != null) {
            validerTaux(tauxCategorie);
            return tauxCategorie;
        }

        return TAUX_DEFAUT;
    }

    // RG-09 : calcul de la commission d'une ligne
    public BigDecimal calculerCommission(
            BigDecimal prixUnitaire,
            int quantite,
            BigDecimal taux) {

        validerDonnees(prixUnitaire, quantite);
        validerTaux(taux);

        return prixUnitaire
                .multiply(BigDecimal.valueOf(quantite))
                .multiply(taux)
                .setScale(ECHELLE_MONETAIRE, RoundingMode.HALF_UP);
    }

    // Calcul du montant net vendeur
    public BigDecimal calculerMontantNet(
            BigDecimal prixUnitaire,
            int quantite,
            BigDecimal taux) {

        validerDonnees(prixUnitaire, quantite);
        validerTaux(taux);

        BigDecimal sousTotal = prixUnitaire
                .multiply(BigDecimal.valueOf(quantite))
                .setScale(ECHELLE_MONETAIRE, RoundingMode.HALF_UP);

        return sousTotal
                .subtract(calculerCommission(
                        prixUnitaire, quantite, taux))
                .setScale(ECHELLE_MONETAIRE, RoundingMode.HALF_UP);
    }

    private void validerDonnees(
            BigDecimal prixUnitaire,
            int quantite) {

        Objects.requireNonNull(
                prixUnitaire,
                "Le prix unitaire ne peut pas etre null");

        if (prixUnitaire.signum() < 0 || quantite <= 0) {
            throw new IllegalArgumentException(
                    "Prix ou quantite invalide");
        }
    }

    private void validerTaux(BigDecimal taux) {
        Objects.requireNonNull(
                taux,
                "Le taux ne peut pas etre null");

        if (taux.signum() < 0
                || taux.compareTo(TAUX_MAXIMUM) > 0) {
            throw new IllegalArgumentException(
                    "Le taux doit etre compris entre 0 et 1");
        }
    }
}
