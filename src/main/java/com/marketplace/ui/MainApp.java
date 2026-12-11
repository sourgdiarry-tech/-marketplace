package com.marketplace.ui;

import java.sql.SQLException;
import java.util.List;

import com.marketplace.dao.ProduitDAO;
import com.marketplace.dao.PanierDAO;
import com.marketplace.modele.Produit;
import com.marketplace.modele.Panier;

public class MainApp {

    public static void main(String[] args) {
        int clientId = 1;
        ProduitDAO produitDAO = new ProduitDAO();
        List<Produit> produits;
        try {
            produits = produitDAO.listerProduits();
        } catch (SQLException e) {
            System.err.println("Erreur lors de la lecture des produits en base : " + e.getMessage());
            return;
        }
        if (produits.isEmpty()) {
            System.out.println("Aucun produit en base; impossible de tester le panier.");
            return;
        }

        Produit produit = produits.get(0);
        System.out.println("Produit de test : " + produit.getId() + " - "
                + produit.getNom() + " - " + produit.getPrix() + " FCFA");
        PanierDAO panierDAO = new PanierDAO();
        Panier panier = panierDAO.getPanierByClient(clientId);
        if (panier == null) {
            System.out.println("Impossible de charger le panier du client " + clientId
                    + ". Verifiez que cet utilisateur existe.");
            return;
        }
        System.out.println("Panier id=" + panier.getId() + " client=" + clientId);

        boolean ajoute = panierDAO.ajouterProduit(panier.getId(), produit.getId());
        System.out.println("Ajout produit " + produit.getId() + " au panier : " + ajoute);
        if (!ajoute) {
            System.out.println("Impossible d'ajouter le produit au panier.");
            return;
        }

        Panier panierRecharge = panierDAO.getPanierByClient(clientId);
        if (panierRecharge == null) {
            System.out.println("Impossible de recharger le panier apres l'ajout.");
            return;
        }
        System.out.println("Nombre de produits differents : "
                + panierRecharge.getProduits().size());
        for (Produit prod : panierRecharge.getProduits()) {
            System.out.println(prod.getNom() + " x" + panierRecharge.getQuantite(prod.getId()));
        }
        System.out.println("Total panier : " + panierRecharge.getTotal() + " FCFA");
    }
}