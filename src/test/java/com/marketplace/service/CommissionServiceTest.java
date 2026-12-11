
package com.marketplace.service;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class CommissionServiceTest {

    CommissionService service = new CommissionService();

    // Test 1 : taux personnalisé de la boutique
    @Test
    void testerTauxBoutique() {

        BigDecimal taux = service.determinerTaux(
                new BigDecimal("0.05"),
                new BigDecimal("0.08")
        );

        assertEquals(new BigDecimal("0.05"), taux);

        System.out.println("Taux boutique : " + taux);
    }

    // Test 2 : taux de la catégorie si boutique null
    @Test
    void testerTauxCategorie() {

        BigDecimal taux = service.determinerTaux(
                null,
                new BigDecimal("0.08")
        );

        assertEquals(new BigDecimal("0.08"), taux);

        System.out.println("Taux categorie : " + taux);
    }

    // Test 3 : taux par défaut si les deux sont null
    @Test
    void testerTauxDefaut() {

        BigDecimal taux = service.determinerTaux(null, null);

        assertEquals(new BigDecimal("0.10"), taux);

        System.out.println("Taux par defaut : " + taux);
    }

    // Test 4 : calcul de la commission et du montant net
    @Test
    void testerCalculCommission() {

        BigDecimal taux = service.determinerTaux(null, null);

        BigDecimal commission = service.calculerCommission(
                new BigDecimal("5000"),
                2,
                taux
        );

        BigDecimal net = service.calculerMontantNet(
                new BigDecimal("5000"),
                2,
                taux
        );

        assertEquals(new BigDecimal("1000.00"), commission);
        assertEquals(new BigDecimal("9000.00"), net);

        System.out.println("Commission : " + commission);
        System.out.println("Montant net : " + net);
    }
}
