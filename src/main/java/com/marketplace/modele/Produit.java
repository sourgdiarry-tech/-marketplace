package com.marketplace.modele;

public class Produit {
    private int id;
    private String nom;
    private String description;
    private double prix;
    private int vendeurId;
    private int stock; // Ajout du champ stock
    private int categorieId; // Ajout du champ categorieId
    public Produit() {}

    public Produit(String nom, String description, double prix, int vendeurId) {
        this.nom = nom;
        this.description = description;
        this.prix = prix;
        this.vendeurId = vendeurId;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public double getPrix() { return prix; }
    public void setPrix(double prix) { this.prix = prix; }

    public int getVendeurId() { return vendeurId; }
    public void setVendeurId(int vendeurId) { this.vendeurId = vendeurId; }

    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }

    public int getCategorieId() { return categorieId; }
    public void setCategorieId(int categorieId) { this.categorieId = categorieId; }
}