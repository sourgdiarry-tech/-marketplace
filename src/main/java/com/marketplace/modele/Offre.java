package com.marketplace.modele;

public class Offre {
    private int id;
    private int produitId;
    private int acheteurId;
    private double montant;
    private String statut; // EN_ATTENTE, ACCEPTEE, REFUSEE

    public Offre() {}

    public Offre(int produitId, int acheteurId, double montant, String statut) {
        this.produitId = produitId;
        this.acheteurId = acheteurId;
        this.montant = montant;
        this.statut = statut;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getProduitId() { return produitId; }
    public void setProduitId(int produitId) { this.produitId = produitId; }

    public int getAcheteurId() { return acheteurId; }
    public void setAcheteurId(int acheteurId) { this.acheteurId = acheteurId; }

    public double getMontant() { return montant; }
    public void setMontant(double montant) { this.montant = montant; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
}