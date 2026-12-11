package com.marketplace.modele;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Panier {
    private int id;
    private int clientId;
    private List<Produit> produits = new ArrayList<>();
    private Map<Integer, Integer> quantites = new HashMap<>();

    public Panier() {}

    public Panier(int clientId) {
        this.clientId = clientId;
    }

    public void ajouterProduit(Produit p) {
        ajouterProduit(p, 1);
    }

    public void ajouterProduit(Produit p, int quantite) {
        if (p == null || quantite <= 0) {
            return;
        }
        if (!quantites.containsKey(p.getId())) {
            produits.add(p);
        }
        quantites.put(p.getId(), quantites.getOrDefault(p.getId(), 0) + quantite);
    }

    public void retirerProduit(int produitId) {
        produits.removeIf(p -> p.getId() == produitId);
        quantites.remove(produitId);
    }

    public int getQuantite(int produitId) {
        return quantites.getOrDefault(produitId, 0);
    }

    public double getTotal() {
        double total = 0;
        for (Produit p : produits) {
            total += p.getPrix() * getQuantite(p.getId());
        }
        return total;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getClientId() { return clientId; }
    public void setClientId(int clientId) { this.clientId = clientId; }

    public List<Produit> getProduits() { return produits; }
    public void setProduits(List<Produit> produits) {
        this.produits = produits != null ? produits : new ArrayList<>();
        quantites.clear();
        for (Produit produit : this.produits) {
            quantites.put(produit.getId(), 1);
        }
    }
}