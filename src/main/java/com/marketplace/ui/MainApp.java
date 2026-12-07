package com.marketplace.ui;

import com.marketplace.dao.UtilisateurDAO;
import com.marketplace.modele.Utilisateur;

public class MainApp {
    public static void main(String[] args) {
        Utilisateur u = new Utilisateur();
        u.setNom("Awa");
       u.setEmail("awa2@test.com");
        u.setMotDePasse("1234");

        UtilisateurDAO dao = new UtilisateurDAO();
        boolean ok = dao.inscrire(u);

        if (ok) {
            System.out.println("INSCRIPTION REUSSIE !");
        } else {
            System.out.println("ECHEC");
        }
    }
}