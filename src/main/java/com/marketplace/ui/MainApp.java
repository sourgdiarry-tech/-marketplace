package com.marketplace.ui;
import com.marketplace.dao.UtilisateurDAO;
import com.marketplace.modele.Utilisateur;

public class MainApp {
    public static void main(String[] args) {
        UtilisateurDAO dao = new UtilisateurDAO();

        // Test CONNEXION avec Awa
        String emailTest = "awa2@test.com";
      String motDePasseTest = "1234";

        Utilisateur u = dao.trouverParEmail(emailTest);
        if (u != null && u.getMotDePasse().equals(motDePasseTest)) {
            System.out.println("CONNEXION REUSSIE ! Bienvenue " + u.getNom());
        } else {
            System.out.println("ECHEC CONNEXION : email ou mot de passe incorrect");
        }
    }
}