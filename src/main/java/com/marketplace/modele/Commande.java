package com.marketplace.modele;

public class Commande {
    private int id;
    private int offreId;
    private int acheteurId;
    private int vendeurId;
    private double montantTotal;
    private String statut; // EN_COURS, LIVREE, ANNULEE

    public Commande() {}

    public Commande(int offreId, int acheteurId, int vendeurId, double montantTotal, String statut) {
        this.offreId = offreId;
        this.acheteurId = acheteurId;
        this.vendeurId = vendeurId;
        this.montantTotal = montantTotal;
        this.statut = statut;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getOffreId() { return offreId; }
    public void setOffreId(int offreId) { this.offreId = offreId; }

    public int getAcheteurId() { return acheteurId; }
    public void setAcheteurId(int acheteurId) { this.acheteurId = acheteurId; }

    public int getVendeurId() { return vendeurId; }
    public void setVendeurId(int vendeurId) { this.vendeurId = vendeurId; }

    public double getMontantTotal() { return montantTotal; }
    public void setMontantTotal(double montantTotal) { this.montantTotal = montantTotal; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
}