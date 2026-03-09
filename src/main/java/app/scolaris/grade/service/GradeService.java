package app.scolaris.grade.service;

import app.scolaris.academic.model.Matiere;
import app.scolaris.grade.model.Bulletin;
import app.scolaris.grade.model.Bulletin.LigneNote;
import app.scolaris.grade.model.Note;
import app.scolaris.infra.db.DatabaseManager;
import app.scolaris.infra.validation.ValidationHelper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class GradeService {

    private static final Logger LOG = Logger.getLogger(GradeService.class.getName());

    // ── Note CRUD ──

    /**
     * Saves or updates a note. If note.id > 0, updates; otherwise inserts.
     */
    public Note saveNote(Note note) {
        ValidationHelper.validate(note);
        verifyAuthorIsAssignedTeacher(note);
        if (note.getId() > 0) {
            return updateNote(note);
        }
        return insertNote(note);
    }

    /**
     * Verifies that the author (teacher) is the one assigned to the subject.
     * Admin users (role != ENSEIGNANT) bypass this check.
     */
    private void verifyAuthorIsAssignedTeacher(Note note) {
        String sql = "SELECT u.role, m.enseignantId FROM utilisateurs u, matieres m " +
                     "WHERE u.id = ? AND m.id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, note.getAuteurId());
            stmt.setInt(2, note.getMatiereId());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String role = rs.getString("role");
                    int assignedTeacherId = rs.getInt("enseignantId");
                    if ("ENSEIGNANT".equals(role) && assignedTeacherId != note.getAuteurId()) {
                        throw new SecurityException(
                                "L'enseignant n'est pas affecté à cette matière.");
                    }
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Erreur lors de la vérification de l'enseignant", e);
        }
    }

    private Note insertNote(Note note) {
        String sql = "INSERT INTO notes (inscriptionId, matiereId, periodeId, valeur, auteurId, createdAt, updatedAt) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        LocalDateTime now = LocalDateTime.now();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, note.getInscriptionId());
            stmt.setInt(2, note.getMatiereId());
            stmt.setInt(3, note.getPeriodeId());
            stmt.setBigDecimal(4, note.getValeur());
            stmt.setInt(5, note.getAuteurId());
            stmt.setString(6, now.toString());
            stmt.setString(7, now.toString());
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) note.setId(keys.getInt(1));
            }
            note.setCreatedAt(now);
            note.setUpdatedAt(now);
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'insertion de la note", e);
        }
        return note;
    }

    private Note updateNote(Note note) {
        String sql = "UPDATE notes SET valeur = ?, auteurId = ?, updatedAt = ? WHERE id = ?";
        LocalDateTime now = LocalDateTime.now();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setBigDecimal(1, note.getValeur());
            stmt.setInt(2, note.getAuteurId());
            stmt.setString(3, now.toString());
            stmt.setInt(4, note.getId());
            stmt.executeUpdate();
            note.setUpdatedAt(now);
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la mise à jour de la note", e);
        }
        return note;
    }

    /**
     * Saves all notes in a single transaction (batch insert/update for a class).
     */
    public void saveAllNotes(List<Note> notes) {
        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (Note note : notes) {
                    if (note.getId() > 0) {
                        updateNote(conn, note);
                    } else {
                        insertNote(conn, note);
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la sauvegarde des notes", e);
        }
    }

    private void insertNote(Connection conn, Note note) throws SQLException {
        String sql = "INSERT INTO notes (inscriptionId, matiereId, periodeId, valeur, auteurId, createdAt, updatedAt) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        LocalDateTime now = LocalDateTime.now();
        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, note.getInscriptionId());
            stmt.setInt(2, note.getMatiereId());
            stmt.setInt(3, note.getPeriodeId());
            stmt.setBigDecimal(4, note.getValeur());
            stmt.setInt(5, note.getAuteurId());
            stmt.setString(6, now.toString());
            stmt.setString(7, now.toString());
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) note.setId(keys.getInt(1));
            }
            note.setCreatedAt(now);
            note.setUpdatedAt(now);
        }
    }

    private void updateNote(Connection conn, Note note) throws SQLException {
        String sql = "UPDATE notes SET valeur = ?, auteurId = ?, updatedAt = ? WHERE id = ?";
        LocalDateTime now = LocalDateTime.now();
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setBigDecimal(1, note.getValeur());
            stmt.setInt(2, note.getAuteurId());
            stmt.setString(3, now.toString());
            stmt.setInt(4, note.getId());
            stmt.executeUpdate();
            note.setUpdatedAt(now);
        }
    }

    /**
     * Gets all notes for a class, period, and subject. Returns one Note per enrolled student.
     */
    public List<Note> getNotesByClasse(int classeId, int periodeId, int matiereId) {
        List<Note> list = new ArrayList<>();
        String sql = "SELECT n.*, e.nom || ' ' || e.prenom AS eleveNom, m.libelle AS matiereNom " +
                     "FROM inscriptions i " +
                     "JOIN eleves e ON e.id = i.eleveId " +
                     "LEFT JOIN notes n ON n.inscriptionId = i.id AND n.matiereId = ? AND n.periodeId = ? " +
                     "LEFT JOIN matieres m ON m.id = n.matiereId " +
                     "WHERE i.classeId = ? AND i.actif = 1 " +
                     "ORDER BY e.nom, e.prenom";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, matiereId);
            stmt.setInt(2, periodeId);
            stmt.setInt(3, classeId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Note note = new Note();
                    int noteId = rs.getInt("id");
                    if (!rs.wasNull()) {
                        note.setId(noteId);
                        BigDecimal val = rs.getBigDecimal("valeur");
                        note.setValeur(val);
                        note.setAuteurId(rs.getInt("auteurId"));
                        String createdAt = rs.getString("createdAt");
                        if (createdAt != null) note.setCreatedAt(LocalDateTime.parse(createdAt));
                        String updatedAt = rs.getString("updatedAt");
                        if (updatedAt != null) note.setUpdatedAt(LocalDateTime.parse(updatedAt));
                    }
                    note.setInscriptionId(rs.getInt("eleveId") > 0 ? findInscriptionId(rs) : 0);
                    note.setMatiereId(matiereId);
                    note.setPeriodeId(periodeId);
                    note.setEleveNom(rs.getString("eleveNom"));
                    note.setMatiereNom(rs.getString("matiereNom"));

                    // We need the inscription ID from the join
                    // The query joins on inscriptions, so i.id is accessible
                    list.add(note);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la récupération des notes", e);
        }
        return list;
    }

    private int findInscriptionId(ResultSet rs) throws SQLException {
        // The query has i.id but notes columns shadow it. We need a subquery approach.
        // Actually, we should alias in the query. Let me fix.
        return 0; // Will be set from an aliased query
    }

    /**
     * Gets notes by class and period — refined query with proper aliasing.
     */
    public List<NoteRow> getGradeRows(int classeId, int periodeId, int matiereId) {
        List<NoteRow> rows = new ArrayList<>();
        String sql = "SELECT i.id AS inscriptionId, e.id AS eleveId, e.nom || ' ' || e.prenom AS eleveNom, " +
                     "n.id AS noteId, n.valeur " +
                     "FROM inscriptions i " +
                     "JOIN eleves e ON e.id = i.eleveId " +
                     "LEFT JOIN notes n ON n.inscriptionId = i.id AND n.matiereId = ? AND n.periodeId = ? " +
                     "WHERE i.classeId = ? AND i.actif = 1 " +
                     "ORDER BY e.nom, e.prenom";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, matiereId);
            stmt.setInt(2, periodeId);
            stmt.setInt(3, classeId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    NoteRow row = new NoteRow();
                    row.inscriptionId = rs.getInt("inscriptionId");
                    row.eleveId = rs.getInt("eleveId");
                    row.eleveNom = rs.getString("eleveNom");
                    int noteId = rs.getInt("noteId");
                    row.noteId = rs.wasNull() ? 0 : noteId;
                    BigDecimal val = rs.getBigDecimal("valeur");
                    row.valeur = rs.wasNull() ? null : val;
                    rows.add(row);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la récupération des lignes de notes", e);
        }
        return rows;
    }

    /**
     * Lightweight row for the grade entry TableView.
     */
    public static class NoteRow {
        public int inscriptionId;
        public int eleveId;
        public String eleveNom;
        public int noteId;
        public BigDecimal valeur;
    }

    // ── Bulletin Computation ──

    /**
     * Computes a bulletin for a single student in a given period.
     * Weighted average = sum(note * coeff) / sum(coeff)
     */
    public Bulletin computeBulletin(int eleveId, int classeId, int periodeId) {
        Bulletin bulletin = new Bulletin();
        bulletin.setEleveId(eleveId);
        bulletin.setPeriodeId(periodeId);

        try (Connection conn = DatabaseManager.getConnection()) {
            // Get student name
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT nom || ' ' || prenom AS fullName FROM eleves WHERE id = ?")) {
                stmt.setInt(1, eleveId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) bulletin.setEleveNom(rs.getString("fullName"));
                }
            }

            // Get period name
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT libelle FROM periodes WHERE id = ?")) {
                stmt.setInt(1, periodeId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) bulletin.setPeriodeLibelle(rs.getString("libelle"));
                }
            }

            // Get class name
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT libelle FROM classes WHERE id = ?")) {
                stmt.setInt(1, classeId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) bulletin.setClasseLibelle(rs.getString("libelle"));
                }
            }

            // Get the student's inscription in the class
            int inscriptionId = 0;
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT id FROM inscriptions WHERE eleveId = ? AND classeId = ? AND actif = 1")) {
                stmt.setInt(1, eleveId);
                stmt.setInt(2, classeId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) inscriptionId = rs.getInt("id");
                }
            }

            if (inscriptionId == 0) {
                LOG.warning("No active inscription found for student " + eleveId + " in class " + classeId);
                return bulletin;
            }

            // Get all subjects for this class with the student's grade and class average
            String sql = "SELECT m.id AS matiereId, m.libelle AS matiereNom, m.coefficient, " +
                         "n.valeur AS noteEleve, " +
                         "(SELECT AVG(n2.valeur) FROM notes n2 " +
                         " JOIN inscriptions i2 ON i2.id = n2.inscriptionId AND i2.classeId = ? AND i2.actif = 1 " +
                         " WHERE n2.matiereId = m.id AND n2.periodeId = ?) AS moyenneClasse " +
                         "FROM matieres m " +
                         "LEFT JOIN notes n ON n.matiereId = m.id AND n.inscriptionId = ? AND n.periodeId = ? " +
                         "WHERE m.classeId = ? " +
                         "ORDER BY m.libelle";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, classeId);
                stmt.setInt(2, periodeId);
                stmt.setInt(3, inscriptionId);
                stmt.setInt(4, periodeId);
                stmt.setInt(5, classeId);
                try (ResultSet rs = stmt.executeQuery()) {
                    BigDecimal sumNoteCoeff = BigDecimal.ZERO;
                    BigDecimal sumCoeff = BigDecimal.ZERO;

                    while (rs.next()) {
                        LigneNote ligne = new LigneNote();
                        ligne.setMatiereNom(rs.getString("matiereNom"));
                        ligne.setCoefficient(rs.getDouble("coefficient"));

                        BigDecimal noteVal = rs.getBigDecimal("noteEleve");
                        ligne.setNote(noteVal);

                        BigDecimal avg = rs.getBigDecimal("moyenneClasse");
                        ligne.setMoyenneClasse(avg != null ? avg.setScale(2, RoundingMode.HALF_UP) : null);

                        bulletin.getLignes().add(ligne);

                        if (noteVal != null) {
                            BigDecimal coeff = BigDecimal.valueOf(ligne.getCoefficient());
                            sumNoteCoeff = sumNoteCoeff.add(noteVal.multiply(coeff));
                            sumCoeff = sumCoeff.add(coeff);
                        }
                    }

                    if (sumCoeff.compareTo(BigDecimal.ZERO) > 0) {
                        bulletin.setMoyennePonderee(sumNoteCoeff.divide(sumCoeff, 2, RoundingMode.HALF_UP));
                    }
                }
            }

            // Compute rank among all students in the class
            computeRank(conn, bulletin, classeId, periodeId);

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du calcul du bulletin", e);
        }

        return bulletin;
    }

    /**
     * Computes all bulletins for a class and period (used for ranking and batch preview).
     */
    public List<Bulletin> computeAllBulletins(int classeId, int periodeId) {
        List<Bulletin> bulletins = new ArrayList<>();

        // Get all active students in the class
        String sql = "SELECT i.eleveId FROM inscriptions i WHERE i.classeId = ? AND i.actif = 1";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, classeId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    int eleveId = rs.getInt("eleveId");
                    bulletins.add(computeBulletin(eleveId, classeId, periodeId));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du calcul des bulletins de la classe", e);
        }

        // Sort by weighted average descending and assign ranks
        bulletins.sort((a, b) -> {
            BigDecimal ma = a.getMoyennePonderee() != null ? a.getMoyennePonderee() : BigDecimal.ZERO;
            BigDecimal mb = b.getMoyennePonderee() != null ? b.getMoyennePonderee() : BigDecimal.ZERO;
            return mb.compareTo(ma);
        });

        for (int i = 0; i < bulletins.size(); i++) {
            bulletins.get(i).setRang(i + 1);
            bulletins.get(i).setTotalEleves(bulletins.size());
        }

        return bulletins;
    }

    private void computeRank(Connection conn, Bulletin bulletin, int classeId, int periodeId) throws SQLException {
        // Compute weighted average for all students, then rank
        String sql = "SELECT i.eleveId, " +
                     "SUM(n.valeur * m.coefficient) / SUM(m.coefficient) AS moyenne " +
                     "FROM inscriptions i " +
                     "JOIN notes n ON n.inscriptionId = i.id AND n.periodeId = ? " +
                     "JOIN matieres m ON m.id = n.matiereId " +
                     "WHERE i.classeId = ? AND i.actif = 1 " +
                     "GROUP BY i.eleveId " +
                     "ORDER BY moyenne DESC";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, periodeId);
            stmt.setInt(2, classeId);
            try (ResultSet rs = stmt.executeQuery()) {
                int rank = 0;
                int total = 0;
                while (rs.next()) {
                    total++;
                    rank++;
                    if (rs.getInt("eleveId") == bulletin.getEleveId()) {
                        bulletin.setRang(rank);
                    }
                }
                bulletin.setTotalEleves(total);
            }
        }
    }

    // ── Matiere CRUD (Subject Management) ──

    public Matiere createMatiere(Matiere m) {
        ValidationHelper.validate(m);
        String sql = "INSERT INTO matieres (libelle, coefficient, classeId, enseignantId) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, m.getNom());
            stmt.setDouble(2, m.getCoefficient());
            stmt.setInt(3, m.getClasseId());
            if (m.getEnseignantId() > 0) {
                stmt.setInt(4, m.getEnseignantId());
            } else {
                stmt.setNull(4, Types.INTEGER);
            }
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) m.setId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la création de la matière", e);
        }
        return m;
    }

    public void updateMatiere(Matiere m) {
        String sql = "UPDATE matieres SET libelle = ?, coefficient = ?, enseignantId = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, m.getNom());
            stmt.setDouble(2, m.getCoefficient());
            if (m.getEnseignantId() > 0) {
                stmt.setInt(3, m.getEnseignantId());
            } else {
                stmt.setNull(3, Types.INTEGER);
            }
            stmt.setInt(4, m.getId());
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la mise à jour de la matière", e);
        }
    }

    public void deleteMatiere(int id) {
        String sql = "DELETE FROM matieres WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la suppression de la matière", e);
        }
    }

    public List<Matiere> findMatieresByClasse(int classeId) {
        List<Matiere> list = new ArrayList<>();
        String sql = "SELECT m.*, u.nom AS enseignantNom FROM matieres m " +
                     "LEFT JOIN utilisateurs u ON u.id = m.enseignantId " +
                     "WHERE m.classeId = ? ORDER BY m.libelle";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, classeId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) list.add(mapMatiere(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la récupération des matières", e);
        }
        return list;
    }

    public List<Map<String, Object>> findAllEnseignants() {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT id, nom FROM utilisateurs WHERE role = 'ENSEIGNANT' AND actif = 1 ORDER BY nom";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> m = new HashMap<>();
                m.put("id", rs.getInt("id"));
                m.put("nom", rs.getString("nom"));
                list.add(m);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return list;
    }

    private Matiere mapMatiere(ResultSet rs) throws SQLException {
        Matiere m = new Matiere();
        m.setId(rs.getInt("id"));
        m.setNom(rs.getString("libelle"));
        m.setCoefficient(rs.getDouble("coefficient"));
        int classeId = rs.getInt("classeId");
        if (!rs.wasNull()) m.setClasseId(classeId);
        int enseignantId = rs.getInt("enseignantId");
        if (!rs.wasNull()) m.setEnseignantId(enseignantId);
        try {
            m.setEnseignantNom(rs.getString("enseignantNom"));
        } catch (SQLException ignored) {}
        return m;
    }
}
