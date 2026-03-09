package app.scolaris.student.service;

import app.scolaris.infra.db.DatabaseManager;
import app.scolaris.infra.validation.ValidationHelper;
import app.scolaris.student.model.Eleve;
import app.scolaris.student.model.Inscription;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class StudentService {

    // ── Eleve CRUD ──

    public Eleve createStudent(Eleve e) {
        ValidationHelper.validate(e);
        String sql = "INSERT INTO eleves (nom, prenom, dateNaissance, genre, tuteurNom, tuteurContact, statut, actif) VALUES (?, ?, ?, ?, ?, ?, ?, 1)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, e.getNom());
            stmt.setString(2, e.getPrenom());
            stmt.setString(3, e.getDateNaissance().toString());
            stmt.setString(4, e.getGenre().name());
            stmt.setString(5, e.getTuteurNom());
            stmt.setString(6, e.getTuteurContact());
            stmt.setString(7, e.getStatut().name());
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) e.setId(keys.getInt(1));
            }
        } catch (SQLException ex) { throw new RuntimeException(ex); }
        return e;
    }

    public void updateStudent(Eleve e) {
        ValidationHelper.validate(e);
        String sql = "UPDATE eleves SET nom = ?, prenom = ?, dateNaissance = ?, genre = ?, tuteurNom = ?, tuteurContact = ?, statut = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, e.getNom());
            stmt.setString(2, e.getPrenom());
            stmt.setString(3, e.getDateNaissance().toString());
            stmt.setString(4, e.getGenre().name());
            stmt.setString(5, e.getTuteurNom());
            stmt.setString(6, e.getTuteurContact());
            stmt.setString(7, e.getStatut().name());
            stmt.setInt(8, e.getId());
            stmt.executeUpdate();
        } catch (SQLException ex) { throw new RuntimeException(ex); }
    }

    public void archiveStudent(int eleveId) {
        String sql = "UPDATE eleves SET statut = 'ARCHIVE' WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, eleveId);
            stmt.executeUpdate();
        } catch (SQLException ex) { throw new RuntimeException(ex); }
    }

    public Optional<Eleve> findById(int id) {
        String sql = "SELECT * FROM eleves WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return Optional.of(mapEleve(rs));
            }
        } catch (SQLException ex) { throw new RuntimeException(ex); }
        return Optional.empty();
    }

    public List<Eleve> search(String query, Integer classeId, Eleve.Statut statut) {
        List<Eleve> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT DISTINCT e.* FROM eleves e ");
        List<Object> params = new ArrayList<>();

        if (classeId != null) {
            sql.append("JOIN inscriptions i ON i.eleveId = e.id AND i.classeId = ? AND i.actif = 1 ");
            params.add(classeId);
        }

        sql.append("WHERE 1=1 ");

        if (query != null && !query.isBlank()) {
            sql.append("AND (e.nom LIKE ? OR e.prenom LIKE ?) ");
            String like = "%" + query.trim() + "%";
            params.add(like);
            params.add(like);
        }

        if (statut != null) {
            sql.append("AND e.statut = ? ");
            params.add(statut.name());
        }

        sql.append("ORDER BY e.nom, e.prenom");

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                Object p = params.get(i);
                if (p instanceof Integer) stmt.setInt(i + 1, (Integer) p);
                else stmt.setString(i + 1, (String) p);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) list.add(mapEleve(rs));
            }
        } catch (SQLException ex) { throw new RuntimeException(ex); }
        return list;
    }

    // ── Inscription ──

    public Inscription enroll(int eleveId, int classeId, int anneeScolaireId) {
        Inscription ins = new Inscription();
        ins.setEleveId(eleveId);
        ins.setClasseId(classeId);
        ins.setAnneeScolaireId(anneeScolaireId);
        ins.setDateInscription(LocalDate.now());
        ins.setActif(true);

        String sql = "INSERT INTO inscriptions (eleveId, classeId, anneeScolaireId, dateInscription, actif) VALUES (?, ?, ?, ?, 1)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, eleveId);
            stmt.setInt(2, classeId);
            stmt.setInt(3, anneeScolaireId);
            stmt.setString(4, ins.getDateInscription().toString());
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) ins.setId(keys.getInt(1));
            }
        } catch (SQLException ex) { throw new RuntimeException(ex); }
        return ins;
    }

    public void transferClass(int eleveId, int newClasseId, int anneeScolaireId) {
        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Deactivate current inscription
                try (PreparedStatement stmt = conn.prepareStatement(
                        "UPDATE inscriptions SET actif = 0, dateTransfert = ? WHERE eleveId = ? AND anneeScolaireId = ? AND actif = 1")) {
                    stmt.setString(1, LocalDate.now().toString());
                    stmt.setInt(2, eleveId);
                    stmt.setInt(3, anneeScolaireId);
                    stmt.executeUpdate();
                }
                // Create new inscription
                try (PreparedStatement stmt = conn.prepareStatement(
                        "INSERT INTO inscriptions (eleveId, classeId, anneeScolaireId, dateInscription, actif) VALUES (?, ?, ?, ?, 1)")) {
                    stmt.setInt(1, eleveId);
                    stmt.setInt(2, newClasseId);
                    stmt.setInt(3, anneeScolaireId);
                    stmt.setString(4, LocalDate.now().toString());
                    stmt.executeUpdate();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException ex) { throw new RuntimeException(ex); }
    }

    public List<Inscription> findInscriptionsByEleve(int eleveId) {
        List<Inscription> list = new ArrayList<>();
        String sql = "SELECT i.*, e.nom || ' ' || e.prenom AS eleveNom, c.libelle AS classeLibelle " +
                     "FROM inscriptions i JOIN eleves e ON e.id = i.eleveId JOIN classes c ON c.id = i.classeId " +
                     "WHERE i.eleveId = ? ORDER BY i.dateInscription DESC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, eleveId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) list.add(mapInscription(rs));
            }
        } catch (SQLException ex) { throw new RuntimeException(ex); }
        return list;
    }

    public Optional<Inscription> findActiveInscription(int eleveId, int anneeScolaireId) {
        String sql = "SELECT i.*, e.nom || ' ' || e.prenom AS eleveNom, c.libelle AS classeLibelle " +
                     "FROM inscriptions i JOIN eleves e ON e.id = i.eleveId JOIN classes c ON c.id = i.classeId " +
                     "WHERE i.eleveId = ? AND i.anneeScolaireId = ? AND i.actif = 1";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, eleveId);
            stmt.setInt(2, anneeScolaireId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return Optional.of(mapInscription(rs));
            }
        } catch (SQLException ex) { throw new RuntimeException(ex); }
        return Optional.empty();
    }

    // ── Mappers ──

    private Eleve mapEleve(ResultSet rs) throws SQLException {
        Eleve e = new Eleve();
        e.setId(rs.getInt("id"));
        e.setNom(rs.getString("nom"));
        e.setPrenom(rs.getString("prenom"));
        e.setDateNaissance(LocalDate.parse(rs.getString("dateNaissance")));
        try {
            e.setGenre(Eleve.Genre.valueOf(rs.getString("genre")));
        } catch (Exception ex) {
            e.setGenre(Eleve.Genre.M);
        }
        e.setTuteurNom(rs.getString("tuteurNom") != null ? rs.getString("tuteurNom") : "");
        e.setTuteurContact(rs.getString("tuteurContact") != null ? rs.getString("tuteurContact") : "");
        try {
            e.setStatut(Eleve.Statut.valueOf(rs.getString("statut")));
        } catch (Exception ex) {
            e.setStatut(Eleve.Statut.ACTIF);
        }
        return e;
    }

    private Inscription mapInscription(ResultSet rs) throws SQLException {
        Inscription i = new Inscription();
        i.setId(rs.getInt("id"));
        i.setEleveId(rs.getInt("eleveId"));
        i.setClasseId(rs.getInt("classeId"));
        i.setAnneeScolaireId(rs.getInt("anneeScolaireId"));
        i.setDateInscription(LocalDate.parse(rs.getString("dateInscription")));
        String dt = rs.getString("dateTransfert");
        if (dt != null && !dt.isEmpty()) i.setDateTransfert(LocalDate.parse(dt));
        i.setActif(rs.getInt("actif") == 1);
        try {
            i.setEleveNom(rs.getString("eleveNom"));
            i.setClasseLibelle(rs.getString("classeLibelle"));
        } catch (SQLException ignored) {}
        return i;
    }
}
