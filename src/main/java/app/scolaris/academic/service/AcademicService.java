package app.scolaris.academic.service;

import app.scolaris.academic.model.AnneeScolaire;
import app.scolaris.academic.model.Classe;
import app.scolaris.academic.model.Periode;
import app.scolaris.infra.db.DatabaseManager;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AcademicService {

    // ── AnneeScolaire CRUD ──

    public AnneeScolaire createAnneeScolaire(AnneeScolaire a) {
        String sql = "INSERT INTO annees_scolaires (libelle, dateDebut, dateFin, active) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, a.getLibelle());
            stmt.setString(2, a.getDateDebut().toString());
            stmt.setString(3, a.getDateFin().toString());
            stmt.setInt(4, a.isActive() ? 1 : 0);
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) a.setId(keys.getInt(1));
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return a;
    }

    public List<AnneeScolaire> findAllAnneeScolaires() {
        List<AnneeScolaire> list = new ArrayList<>();
        String sql = "SELECT * FROM annees_scolaires ORDER BY dateDebut DESC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) list.add(mapAnneeScolaire(rs));
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }

    public Optional<AnneeScolaire> findActiveAnneeScolaire() {
        String sql = "SELECT * FROM annees_scolaires WHERE active = 1 LIMIT 1";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) return Optional.of(mapAnneeScolaire(rs));
        } catch (SQLException e) { throw new RuntimeException(e); }
        return Optional.empty();
    }

    public void activateAnneeScolaire(int id) {
        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement deactivate = conn.prepareStatement("UPDATE annees_scolaires SET active = 0");
                 PreparedStatement activate = conn.prepareStatement("UPDATE annees_scolaires SET active = 1 WHERE id = ?")) {
                deactivate.executeUpdate();
                activate.setInt(1, id);
                activate.executeUpdate();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    private AnneeScolaire mapAnneeScolaire(ResultSet rs) throws SQLException {
        AnneeScolaire a = new AnneeScolaire();
        a.setId(rs.getInt("id"));
        a.setLibelle(rs.getString("libelle"));
        a.setDateDebut(LocalDate.parse(rs.getString("dateDebut")));
        a.setDateFin(LocalDate.parse(rs.getString("dateFin")));
        a.setActive(rs.getInt("active") == 1);
        return a;
    }

    // ── Classe CRUD ──

    public Classe createClasse(Classe c) {
        String sql = "INSERT INTO classes (libelle, niveau, anneeScolaireId) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, c.getLibelle());
            stmt.setString(2, c.getNiveau());
            stmt.setInt(3, c.getAnneeScolaireId());
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) c.setId(keys.getInt(1));
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return c;
    }

    public List<Classe> findClassesByAnnee(int anneeScolaireId) {
        List<Classe> list = new ArrayList<>();
        String sql = "SELECT * FROM classes WHERE anneeScolaireId = ? ORDER BY libelle";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, anneeScolaireId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) list.add(mapClasse(rs));
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }

    public List<Classe> findAllClasses() {
        List<Classe> list = new ArrayList<>();
        String sql = "SELECT * FROM classes ORDER BY libelle";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) list.add(mapClasse(rs));
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }

    public void updateClasse(Classe c) {
        String sql = "UPDATE classes SET libelle = ?, niveau = ?, anneeScolaireId = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, c.getLibelle());
            stmt.setString(2, c.getNiveau());
            stmt.setInt(3, c.getAnneeScolaireId());
            stmt.setInt(4, c.getId());
            stmt.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    public void deleteClasse(int id) {
        String sql = "DELETE FROM classes WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    private Classe mapClasse(ResultSet rs) throws SQLException {
        Classe c = new Classe();
        c.setId(rs.getInt("id"));
        c.setLibelle(rs.getString("libelle"));
        c.setNiveau(rs.getString("niveau"));
        int anneeId = rs.getInt("anneeScolaireId");
        if (!rs.wasNull()) c.setAnneeScolaireId(anneeId);
        return c;
    }

    // ── Periode CRUD ──

    public Periode createPeriode(Periode p) {
        String sql = "INSERT INTO periodes (anneeScolaireId, libelle, type, ordre) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, p.getAnneeScolaireId());
            stmt.setString(2, p.getLibelle());
            stmt.setString(3, p.getType().name());
            stmt.setInt(4, p.getOrdre());
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) p.setId(keys.getInt(1));
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return p;
    }

    public List<Periode> findPeriodesByAnnee(int anneeScolaireId) {
        List<Periode> list = new ArrayList<>();
        String sql = "SELECT * FROM periodes WHERE anneeScolaireId = ? ORDER BY ordre";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, anneeScolaireId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) list.add(mapPeriode(rs));
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }

    public void deletePeriode(int id) {
        String sql = "DELETE FROM periodes WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    private Periode mapPeriode(ResultSet rs) throws SQLException {
        Periode p = new Periode();
        p.setId(rs.getInt("id"));
        p.setAnneeScolaireId(rs.getInt("anneeScolaireId"));
        p.setLibelle(rs.getString("libelle"));
        p.setType(Periode.Type.valueOf(rs.getString("type")));
        p.setOrdre(rs.getInt("ordre"));
        return p;
    }
}
