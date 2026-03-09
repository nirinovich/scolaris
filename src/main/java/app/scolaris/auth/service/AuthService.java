package app.scolaris.auth.service;

import app.scolaris.auth.model.Utilisateur;
import app.scolaris.infra.db.DatabaseManager;
import app.scolaris.infra.security.PasswordService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Optional;

public class AuthService {
    public Optional<Utilisateur> login(String email, String password) {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "SELECT * FROM utilisateurs WHERE email = ? AND actif = 1")) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String hash = rs.getString("motDePasseHash");
                    if (PasswordService.verify(password, hash)) {
                        Utilisateur user = new Utilisateur();
                        user.setId(rs.getInt("id"));
                        user.setNom(rs.getString("nom"));
                        user.setEmail(rs.getString("email"));
                        user.setMotDePasseHash(hash);
                        user.setRole(Utilisateur.Role.valueOf(rs.getString("role")));
                        user.setActif(rs.getInt("actif") == 1);
                        return Optional.of(user);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return Optional.empty();
    }
}