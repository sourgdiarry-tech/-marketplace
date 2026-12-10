package com.marketplace.ui;

import java.util.List;

import com.marketplace.dao.ProduitDAO;
import com.marketplace.dao.OffreDAO;
import com.marketplace.modele.Produit;

public class MainApp {

    public static void main(String[] args) {
        ProduitDAO dao = new ProduitDAO();
        OffreDAO offreDao = new OffreDAO();
        offreDao.proposerOffre(1, 2, 80000);
        // 1. On crée un produit test
        Produit p = new Produit("iPhone 13", "Très bon état", 250000, 1);
        boolean ok = dao.ajouterProduit(p);
        System.out.println("Produit ajouté ? " + ok);

        // 2. On liste tous les produits
        List<Produit> liste = dao.listerProduits();
        for (Produit prod : liste) {
            System.out.println(prod.getId() + " - " + prod.getNom() + " : " + prod.getPrix());
        }
    }
}
