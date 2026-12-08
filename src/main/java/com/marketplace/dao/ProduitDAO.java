package com.marketplace.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

import com.marketplace.modele.Produit;

public class ProduitDAO {

    public boolean ajouterProduit(Produit p) {
        try (Connection c = Connexion.getConnection()) {
            String sql = "INSERT INTO produit (titre, description, prix, vendeur_id) VALUES (?, ?, ?, ?)";
            PreparedStatement ps = c.prepareStatement(sql);
            ps.setString(1, p.getNom());
            ps.setString(2, p.getDescription());
            ps.setDouble(3, p.getPrix());
            ps.setInt(4, p.getVendeurId());
            ps.executeUpdate();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<Produit> listerProduits() {
        List<Produit> liste = new ArrayList<>();
        try (Connection c = Connexion.getConnection()) {
            String sql = "SELECT * FROM produit";
            PreparedStatement ps = c.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Produit p = new Produit();
                p.setId(rs.getInt("id"));
                p.setNom(rs.getString("titre"));
                p.setDescription(rs.getString("description"));
                p.setPrix(rs.getDouble("prix"));
                p.setVendeurId(rs.getInt("vendeur_id"));
                liste.add(p);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return liste;
    }
}