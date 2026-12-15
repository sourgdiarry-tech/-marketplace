package com.marketplace.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.security.GeneralSecurityException;
import java.util.Arrays;

import com.marketplace.modele.Utilisateur;
import com.marketplace.service.MotDePasseService;

public class UtilisateurDAO {
    public boolean adminExiste() throws SQLException {
        try (Connection c = Connexion.getConnection()) {
            if (c == null) {
                throw new SQLException("Connexion a la base de donnees indisponible");
            }
            return adminExiste(c);
        }
    }

    private boolean adminExiste(Connection c) throws SQLException {
        String sql = "SELECT 1 FROM utilisateur WHERE role = 'ADMIN' LIMIT 1";
        try (PreparedStatement ps = c.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            return rs.next();
        }
    }

    public boolean inscrire(Utilisateur u) throws SQLException {
        if (u == null
                || u.getNom() == null || u.getNom().trim().isEmpty()
                || u.getEmail() == null || u.getEmail().trim().isEmpty()
                || u.getMotDePasse() == null || u.getMotDePasse().trim().isEmpty()) {
            return false;
        }

        String role = u.getRole();
        if (role == null || role.trim().isEmpty()) {
            role = "CLIENT";
        } else {
            role = role.trim().toUpperCase();
        }

        if (!role.equals("CLIENT") && !role.equals("VENDEUR") && !role.equals("ADMIN")) {
            return false;
        }

        char[] motDePasse = u.getMotDePasse().toCharArray();
        MotDePasseService.Empreinte empreinte;
        try {
            empreinte = MotDePasseService.hacher(motDePasse);
        } catch (GeneralSecurityException ex) {
            throw new SQLException("Impossible de sécuriser le mot de passe.", ex);
        } finally {
            Arrays.fill(motDePasse, '\0');
        }

        String sql = "INSERT INTO utilisateur "
                + "(nom, email, mot_de_passe_hache, sel, role) VALUES (?, ?, ?, ?, ?)";

        try (Connection c = Connexion.getConnection()) {
            if (c == null) {
                throw new SQLException("Connexion a la base de donnees indisponible");
            }
            if (role.equals("ADMIN")) {
                try (PreparedStatement lock = c.prepareStatement("SELECT GET_LOCK(?, 10)")) {
                    lock.setString(1, "marketplace_single_admin");
                    try (ResultSet rs = lock.executeQuery()) {
                        if (!rs.next() || rs.getInt(1) != 1) {
                            throw new SQLException("Impossible de réserver la création du compte ADMIN.");
                        }
                    }
                }
                if (adminExiste(c)) {
                    throw new SQLException("Un compte ADMIN existe déjà.");
                }
            }

            try (PreparedStatement ps = c.prepareStatement(sql,
                    java.sql.Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, u.getNom().trim());
                ps.setString(2, u.getEmail().trim());
                ps.setString(3, empreinte.hache());
                ps.setString(4, empreinte.sel());
                ps.setString(5, role);

                if (ps.executeUpdate() > 0) {
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            u.setId(keys.getInt(1));
                        }
                    }
                    u.setRole(role);
                    return true;
                }
            }
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1062 && role.equals("ADMIN")) {
                throw new SQLException(
                        "Un compte ADMIN existe déjà ou cette adresse e-mail est utilisée.", ex);
            }
            if (ex.getErrorCode() == 1062) {
                throw new SQLException("Cette adresse e-mail est déjà utilisée.", ex);
            }
            throw ex;
        }
        return false;
    }

    public Utilisateur authentifier(String email, char[] motDePasse) throws SQLException {
        if (email == null || email.trim().isEmpty()
                || motDePasse == null || motDePasse.length == 0) {
            return null;
        }

        String sql = "SELECT id, nom, email, mot_de_passe_hache, sel, role "
                + "FROM utilisateur WHERE email = ?";

        try (Connection conn = Connexion.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next() && MotDePasseService.verifier(motDePasse,
                        rs.getString("mot_de_passe_hache"), rs.getString("sel"))) {
                    Utilisateur u = new Utilisateur();
                    u.setId(rs.getInt("id"));
                    u.setNom(rs.getString("nom"));
                    u.setEmail(rs.getString("email"));
                    u.setRole(rs.getString("role"));
                    return u;
                }
            }
        } catch (GeneralSecurityException ex) {
            throw new SQLException("Impossible de vérifier le mot de passe.", ex);
        }
        return null;
    }
}