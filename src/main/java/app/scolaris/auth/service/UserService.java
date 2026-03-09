package app.scolaris.auth.service;

import app.scolaris.auth.model.Utilisateur;
import app.scolaris.infra.db.DatabaseManager;
import app.scolaris.infra.security.PasswordService;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * CRUD operations for staff accounts (utilisateurs).
 * Admin-only functionality.
 */
public class UserService {

    public List<Utilisateur> findAll() {
        List<Utilisateur> list = new ArrayList<>();
        String sql = "SELECT * FROM utilisateurs ORDER BY nom";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapUser(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la récupération des utilisateurs", e);
        }
        return list;
    }

    public Optional<Utilisateur> findById(int id) {
        String sql = "SELECT * FROM utilisateurs WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return Optional.of(mapUser(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return Optional.empty();
    }

    public Utilisateur create(String nom, String email, String password, Utilisateur.Role role) {
        String hash = PasswordService.hash(password);
        String sql = "INSERT INTO utilisateurs (nom, email, motDePasseHash, role, actif) VALUES (?, ?, ?, ?, 1)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, nom);
            stmt.setString(2, email);
            stmt.setString(3, hash);
            stmt.setString(4, role.name());
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    Utilisateur u = new Utilisateur();
                    u.setId(keys.getInt(1));
                    u.setNom(nom);
                    u.setEmail(email);
                    u.setMotDePasseHash(hash);
                    u.setRole(role);
                    u.setActif(true);
                    return u;
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la création de l'utilisateur", e);
        }
        throw new RuntimeException("Impossible de créer l'utilisateur");
    }

    public void update(int id, String nom, String email, Utilisateur.Role role) {
        String sql = "UPDATE utilisateurs SET nom = ?, email = ?, role = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, nom);
            stmt.setString(2, email);
            stmt.setString(3, role.name());
            stmt.setInt(4, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la mise à jour de l'utilisateur", e);
        }
    }

    public void resetPassword(int id, String newPassword) {
        String hash = PasswordService.hash(newPassword);
        String sql = "UPDATE utilisateurs SET motDePasseHash = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, hash);
            stmt.setInt(2, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la réinitialisation du mot de passe", e);
        }
    }

    public void deactivate(int id) {
        String sql = "UPDATE utilisateurs SET actif = 0 WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la désactivation de l'utilisateur", e);
        }
    }

    public void activate(int id) {
        String sql = "UPDATE utilisateurs SET actif = 1 WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'activation de l'utilisateur", e);
        }
    }

    private Utilisateur mapUser(ResultSet rs) throws SQLException {
        Utilisateur u = new Utilisateur();
        u.setId(rs.getInt("id"));
        u.setNom(rs.getString("nom"));
        u.setEmail(rs.getString("email"));
        u.setMotDePasseHash(rs.getString("motDePasseHash"));
        u.setRole(Utilisateur.Role.valueOf(rs.getString("role")));
        u.setActif(rs.getInt("actif") == 1);
        return u;
    }
}
