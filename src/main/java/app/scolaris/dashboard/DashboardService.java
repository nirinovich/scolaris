package app.scolaris.dashboard;

import app.scolaris.infra.db.DatabaseManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Read-only aggregation queries that power the dashboard KPIs.
 * All queries target the active academic year.
 */
public class DashboardService {

    // ── KPI 1: Active enrollment count ──────────────────────────────────
    public int getActiveEnrollmentCount() {
        String sql = """
                SELECT COUNT(*) AS cnt
                FROM inscriptions i
                JOIN annees_scolaires a ON i.anneeScolaireId = a.id
                WHERE a.active = 1
                  AND i.dateTransfert IS NULL
                """;
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt("cnt") : 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    // ── KPI 2: Tuition collection rate (%) ──────────────────────────────
    public BigDecimal getCollectionRate() {
        String sql = """
                SELECT COALESCE(SUM(e.montant), 0) AS totalOwed,
                       COALESCE((SELECT SUM(v.montant)
                                 FROM versements v
                                 JOIN echeances e2 ON v.echeanceId = e2.id
                                 JOIN plans_scolarite p2 ON e2.planId = p2.id
                                 JOIN inscriptions i2 ON p2.inscriptionId = i2.id
                                 JOIN annees_scolaires a2 ON i2.anneeScolaireId = a2.id
                                 WHERE a2.active = 1), 0) AS totalPaid
                FROM echeances e
                JOIN plans_scolarite p ON e.planId = p.id
                JOIN inscriptions i ON p.inscriptionId = i.id
                JOIN annees_scolaires a ON i.anneeScolaireId = a.id
                WHERE a.active = 1
                """;
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                BigDecimal owed = rs.getBigDecimal("totalOwed");
                BigDecimal paid = rs.getBigDecimal("totalPaid");
                if (owed.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
                return paid.multiply(BigDecimal.valueOf(100))
                        .divide(owed, 1, RoundingMode.HALF_UP);
            }
            return BigDecimal.ZERO;
        } catch (SQLException e) {
            e.printStackTrace();
            return BigDecimal.ZERO;
        }
    }

    // ── KPI 3: Per-class average grades ─────────────────────────────────
    public List<ClasseSummary> getClassAverages() {
        String sql = """
                SELECT c.id AS classeId,
                       c.nom AS classeNom,
                       COUNT(DISTINCT i.eleveId) AS studentCount,
                       COALESCE(AVG(n.valeur), 0) AS avgGrade
                FROM classes c
                JOIN annees_scolaires a ON c.anneeScolaireId = a.id
                LEFT JOIN inscriptions i ON i.classeId = c.id AND i.dateTransfert IS NULL
                LEFT JOIN notes n ON n.inscriptionId = i.id
                WHERE a.active = 1
                GROUP BY c.id, c.nom
                ORDER BY c.nom
                """;
        List<ClasseSummary> result = new ArrayList<>();
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new ClasseSummary(
                        rs.getInt("classeId"),
                        rs.getString("classeNom"),
                        rs.getInt("studentCount"),
                        rs.getBigDecimal("avgGrade").setScale(2, RoundingMode.HALF_UP)
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    // ── Alert cards ─────────────────────────────────────────────────────
    public int getOverduePaymentCount() {
        String sql = """
                SELECT COUNT(DISTINCT el.id) AS cnt
                FROM echeances e
                JOIN plans_scolarite p ON e.planId = p.id
                JOIN inscriptions i ON p.inscriptionId = i.id
                JOIN annees_scolaires a ON i.anneeScolaireId = a.id
                JOIN eleves el ON i.eleveId = el.id
                WHERE a.active = 1
                  AND e.statut = 'EN_RETARD'
                """;
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt("cnt") : 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    public int getMissingGradesCount() {
        // Count inscriptions that have no grade yet for any subject in the active year
        String sql = """
                SELECT COUNT(*) AS cnt
                FROM inscriptions i
                JOIN annees_scolaires a ON i.anneeScolaireId = a.id
                JOIN matieres m ON m.classeId = i.classeId
                LEFT JOIN notes n ON n.inscriptionId = i.id AND n.matiereId = m.id
                WHERE a.active = 1
                  AND i.dateTransfert IS NULL
                  AND n.id IS NULL
                """;
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt("cnt") : 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    // ── DTO ─────────────────────────────────────────────────────────────
    public static class ClasseSummary {
        private final int classeId;
        private final String classeNom;
        private final int studentCount;
        private final BigDecimal avgGrade;

        public ClasseSummary(int classeId, String classeNom, int studentCount, BigDecimal avgGrade) {
            this.classeId = classeId;
            this.classeNom = classeNom;
            this.studentCount = studentCount;
            this.avgGrade = avgGrade;
        }

        public int getClasseId() { return classeId; }
        public String getClasseNom() { return classeNom; }
        public int getStudentCount() { return studentCount; }
        public BigDecimal getAvgGrade() { return avgGrade; }

        @Override
        public String toString() {
            return classeNom + " — " + studentCount + " élèves — Moy. " + avgGrade;
        }
    }
}
