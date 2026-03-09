package app.scolaris.payment.service;

import app.scolaris.infra.db.DatabaseManager;
import app.scolaris.infra.validation.ValidationHelper;
import app.scolaris.payment.model.Echeance;
import app.scolaris.payment.model.PlanScolarite;
import app.scolaris.payment.model.Versement;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

public class PaymentService {

    private static final Logger LOG = Logger.getLogger(PaymentService.class.getName());

    // ── PlanScolarite ──

    /**
     * Creates a tuition plan with instalments in a single transaction.
     */
    public PlanScolarite createPlan(PlanScolarite plan, List<Echeance> echeances) {
        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Insert plan
                String planSql = "INSERT INTO plans_scolarite (libelle, montant, inscriptionId, statut, noteExoneration) VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(planSql, Statement.RETURN_GENERATED_KEYS)) {
                    stmt.setString(1, "Plan de scolarité");
                    stmt.setBigDecimal(2, plan.getMontantTotal());
                    stmt.setInt(3, plan.getInscriptionId());
                    stmt.setString(4, plan.getStatut().name());
                    stmt.setString(5, plan.getNoteExoneration());
                    stmt.executeUpdate();
                    try (ResultSet keys = stmt.getGeneratedKeys()) {
                        if (keys.next()) plan.setId(keys.getInt(1));
                    }
                }

                // Insert echeances
                String echSql = "INSERT INTO echeances (planId, dateEcheance, montant, statut) VALUES (?, ?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(echSql, Statement.RETURN_GENERATED_KEYS)) {
                    for (Echeance e : echeances) {
                        e.setPlanId(plan.getId());
                        stmt.setInt(1, plan.getId());
                        stmt.setString(2, e.getDateEcheance().toString());
                        stmt.setBigDecimal(3, e.getMontant());
                        stmt.setString(4, e.getStatut().name());
                        stmt.executeUpdate();
                        try (ResultSet keys = stmt.getGeneratedKeys()) {
                            if (keys.next()) e.setId(keys.getInt(1));
                        }
                    }
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la création du plan", e);
        }
        return plan;
    }

    /**
     * Records a payment against an instalment.
     * Validates amount ≤ remaining balance, recalculates instalment status.
     */
    public Versement addVersement(Versement v) {
        ValidationHelper.validate(v);
        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Get echeance info
                Echeance echeance = findEcheanceById(conn, v.getEcheanceId());
                if (echeance == null) {
                    throw new IllegalArgumentException("Échéance introuvable: " + v.getEcheanceId());
                }

                // Calculate amount already paid for this echeance
                BigDecimal alreadyPaid = getTotalPaidForEcheance(conn, v.getEcheanceId());
                BigDecimal remaining = echeance.getMontant().subtract(alreadyPaid);

                if (v.getMontant().compareTo(remaining) > 0) {
                    throw new IllegalArgumentException(
                            "Le montant (" + v.getMontant() + ") dépasse le solde restant (" + remaining + ")");
                }

                // Insert versement
                String sql = "INSERT INTO versements (inscriptionId, echeanceId, dateVersement, montant, methodePaiement) VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    // Get inscriptionId from plan
                    int inscriptionId = getInscriptionIdForEcheance(conn, v.getEcheanceId());
                    stmt.setInt(1, inscriptionId);
                    stmt.setInt(2, v.getEcheanceId());
                    stmt.setString(3, v.getDateVersement().toString());
                    stmt.setBigDecimal(4, v.getMontant());
                    stmt.setString(5, v.getMethodePaiement().name());
                    stmt.executeUpdate();
                    try (ResultSet keys = stmt.getGeneratedKeys()) {
                        if (keys.next()) v.setId(keys.getInt(1));
                    }
                }

                // Recalculate echeance status
                BigDecimal newTotal = alreadyPaid.add(v.getMontant());
                Echeance.Statut newStatus;
                if (newTotal.compareTo(echeance.getMontant()) >= 0) {
                    newStatus = Echeance.Statut.PAYE;
                } else if (newTotal.compareTo(BigDecimal.ZERO) > 0) {
                    newStatus = Echeance.Statut.PARTIEL;
                } else {
                    newStatus = Echeance.Statut.EN_ATTENTE;
                }

                try (PreparedStatement stmt = conn.prepareStatement(
                        "UPDATE echeances SET statut = ? WHERE id = ?")) {
                    stmt.setString(1, newStatus.name());
                    stmt.setInt(2, v.getEcheanceId());
                    stmt.executeUpdate();
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'enregistrement du versement", e);
        }
        return v;
    }

    /**
     * Updates overdue statuses: echeances past due date that are not fully paid → EN_RETARD.
     * Called at startup and when loading payment screens.
     */
    public void refreshOverdueStatuses() {
        String sql = "UPDATE echeances SET statut = 'EN_RETARD' " +
                     "WHERE dateEcheance < ? AND statut NOT IN ('PAYE')";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, LocalDate.now().toString());
            int updated = stmt.executeUpdate();
            if (updated > 0) {
                LOG.info("Mise à jour de " + updated + " échéance(s) en retard.");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la mise à jour des statuts", e);
        }
    }

    /**
     * Gets the remaining balance for a plan (total - sum of all payments).
     */
    public BigDecimal getBalance(int planId) {
        String sql = "SELECT p.montant AS total, " +
                     "COALESCE((SELECT SUM(v.montant) FROM versements v " +
                     "  JOIN echeances e ON e.id = v.echeanceId WHERE e.planId = ?), 0) AS paye " +
                     "FROM plans_scolarite p WHERE p.id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, planId);
            stmt.setInt(2, planId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    BigDecimal total = rs.getBigDecimal("total");
                    BigDecimal paye = rs.getBigDecimal("paye");
                    return total.subtract(paye);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return BigDecimal.ZERO;
    }

    /**
     * Gets a school-wide payment overview for the active year.
     */
    public List<PaymentSummary> getSchoolOverview() {
        List<PaymentSummary> list = new ArrayList<>();
        String sql = "SELECT el.nom || ' ' || el.prenom AS eleveNom, " +
                     "c.libelle AS classeLibelle, " +
                     "ps.id AS planId, ps.montant AS totalDu, ps.statut AS planStatut, " +
                     "COALESCE((SELECT SUM(v.montant) FROM versements v " +
                     "  JOIN echeances e ON e.id = v.echeanceId WHERE e.planId = ps.id), 0) AS totalPaye, " +
                     "CASE WHEN EXISTS (SELECT 1 FROM echeances e WHERE e.planId = ps.id AND e.statut = 'EN_RETARD') " +
                     "  THEN 1 ELSE 0 END AS hasOverdue " +
                     "FROM plans_scolarite ps " +
                     "JOIN inscriptions i ON i.id = ps.inscriptionId " +
                     "JOIN eleves el ON el.id = i.eleveId " +
                     "JOIN classes c ON c.id = i.classeId " +
                     "JOIN annees_scolaires a ON a.id = i.anneeScolaireId AND a.active = 1 " +
                     "ORDER BY el.nom, el.prenom";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                PaymentSummary s = new PaymentSummary();
                s.eleveNom = rs.getString("eleveNom");
                s.classeLibelle = rs.getString("classeLibelle");
                s.planId = rs.getInt("planId");
                s.totalDu = rs.getBigDecimal("totalDu");
                s.planStatut = rs.getString("planStatut");
                s.totalPaye = rs.getBigDecimal("totalPaye");
                s.solde = s.totalDu.subtract(s.totalPaye);
                s.hasOverdue = rs.getInt("hasOverdue") == 1;

                if ("EXONERE".equals(s.planStatut)) {
                    s.statusLabel = "EXONÉRÉ";
                } else if (s.solde.compareTo(BigDecimal.ZERO) <= 0) {
                    s.statusLabel = "SOLDÉ";
                } else if (s.hasOverdue) {
                    s.statusLabel = "EN RETARD";
                } else if (s.totalPaye.compareTo(BigDecimal.ZERO) > 0) {
                    s.statusLabel = "PARTIEL";
                } else {
                    s.statusLabel = "EN ATTENTE";
                }

                list.add(s);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return list;
    }

    // ── Plan queries ──

    public Optional<PlanScolarite> findPlanByInscription(int inscriptionId) {
        String sql = "SELECT ps.*, el.nom || ' ' || el.prenom AS eleveNom, c.libelle AS classeLibelle " +
                     "FROM plans_scolarite ps " +
                     "JOIN inscriptions i ON i.id = ps.inscriptionId " +
                     "JOIN eleves el ON el.id = i.eleveId " +
                     "JOIN classes c ON c.id = i.classeId " +
                     "WHERE ps.inscriptionId = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, inscriptionId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return Optional.of(mapPlan(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return Optional.empty();
    }

    public List<Echeance> findEcheancesByPlan(int planId) {
        List<Echeance> list = new ArrayList<>();
        String sql = "SELECT e.*, COALESCE((SELECT SUM(v.montant) FROM versements v WHERE v.echeanceId = e.id), 0) AS montantPaye " +
                     "FROM echeances e WHERE e.planId = ? ORDER BY e.dateEcheance";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, planId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) list.add(mapEcheance(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return list;
    }

    public List<Versement> findVersementsByEcheance(int echeanceId) {
        List<Versement> list = new ArrayList<>();
        String sql = "SELECT * FROM versements WHERE echeanceId = ? ORDER BY dateVersement";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, echeanceId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) list.add(mapVersement(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return list;
    }

    // ── Helpers ──

    private BigDecimal getTotalPaidForEcheance(Connection conn, int echeanceId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(montant), 0) AS total FROM versements WHERE echeanceId = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, echeanceId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getBigDecimal("total");
            }
        }
        return BigDecimal.ZERO;
    }

    private Echeance findEcheanceById(Connection conn, int id) throws SQLException {
        String sql = "SELECT e.*, COALESCE((SELECT SUM(v.montant) FROM versements v WHERE v.echeanceId = e.id), 0) AS montantPaye " +
                     "FROM echeances e WHERE e.id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return mapEcheance(rs);
            }
        }
        return null;
    }

    private int getInscriptionIdForEcheance(Connection conn, int echeanceId) throws SQLException {
        String sql = "SELECT p.inscriptionId FROM plans_scolarite p " +
                     "JOIN echeances e ON e.planId = p.id WHERE e.id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, echeanceId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getInt("inscriptionId");
            }
        }
        return 0;
    }

    // ── Mappers ──

    private PlanScolarite mapPlan(ResultSet rs) throws SQLException {
        PlanScolarite p = new PlanScolarite();
        p.setId(rs.getInt("id"));
        p.setMontantTotal(rs.getBigDecimal("montant"));
        int inscId = rs.getInt("inscriptionId");
        if (!rs.wasNull()) p.setInscriptionId(inscId);
        try {
            p.setStatut(PlanScolarite.Statut.valueOf(rs.getString("statut")));
        } catch (Exception e) {
            p.setStatut(PlanScolarite.Statut.ACTIF);
        }
        p.setNoteExoneration(rs.getString("noteExoneration"));
        try {
            p.setEleveNom(rs.getString("eleveNom"));
            p.setClasseLibelle(rs.getString("classeLibelle"));
        } catch (SQLException ignored) {}
        return p;
    }

    private Echeance mapEcheance(ResultSet rs) throws SQLException {
        Echeance e = new Echeance();
        e.setId(rs.getInt("id"));
        e.setPlanId(rs.getInt("planId"));
        e.setMontant(rs.getBigDecimal("montant"));
        e.setDateEcheance(LocalDate.parse(rs.getString("dateEcheance")));
        try {
            e.setStatut(Echeance.Statut.valueOf(rs.getString("statut")));
        } catch (Exception ex) {
            e.setStatut(Echeance.Statut.EN_ATTENTE);
        }
        try {
            e.setMontantPaye(rs.getBigDecimal("montantPaye"));
        } catch (SQLException ignored) {}
        return e;
    }

    private Versement mapVersement(ResultSet rs) throws SQLException {
        Versement v = new Versement();
        v.setId(rs.getInt("id"));
        v.setEcheanceId(rs.getInt("echeanceId"));
        v.setMontant(rs.getBigDecimal("montant"));
        v.setDateVersement(LocalDate.parse(rs.getString("dateVersement")));
        try {
            v.setMethodePaiement(Versement.MethodePaiement.valueOf(rs.getString("methodePaiement")));
        } catch (Exception e) {
            v.setMethodePaiement(Versement.MethodePaiement.ESPECES);
        }
        return v;
    }

    /**
     * DTO for the school-wide payment overview table.
     */
    public static class PaymentSummary {
        public String eleveNom;
        public String classeLibelle;
        public int planId;
        public BigDecimal totalDu;
        public BigDecimal totalPaye;
        public BigDecimal solde;
        public String planStatut;
        public boolean hasOverdue;
        public String statusLabel;
    }
}
