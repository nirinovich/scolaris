package app.scolaris.payment.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Echeance {

    public enum Statut { EN_ATTENTE, PAYE, PARTIEL, EN_RETARD }

    private int id;

    @Min(value = 1, message = "Le plan de scolarité est obligatoire")
    private int planId;

    @NotNull(message = "Le montant est obligatoire")
    @DecimalMin(value = "0.01", message = "Le montant doit être supérieur à 0")
    private BigDecimal montant;

    @NotNull(message = "La date d'échéance est obligatoire")
    private LocalDate dateEcheance;

    @NotNull(message = "Le statut est obligatoire")
    private Statut statut = Statut.EN_ATTENTE;

    // Computed
    private BigDecimal montantPaye;

    public Echeance() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getPlanId() { return planId; }
    public void setPlanId(int planId) { this.planId = planId; }

    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal montant) { this.montant = montant; }

    public LocalDate getDateEcheance() { return dateEcheance; }
    public void setDateEcheance(LocalDate dateEcheance) { this.dateEcheance = dateEcheance; }

    public Statut getStatut() { return statut; }
    public void setStatut(Statut statut) { this.statut = statut; }

    public BigDecimal getMontantPaye() { return montantPaye; }
    public void setMontantPaye(BigDecimal montantPaye) { this.montantPaye = montantPaye; }

    /**
     * Returns the remaining balance on this instalment.
     */
    public BigDecimal getSolde() {
        BigDecimal paid = montantPaye != null ? montantPaye : BigDecimal.ZERO;
        return montant.subtract(paid);
    }

    @Override
    public String toString() {
        return "Échéance " + dateEcheance + " — " + montant + " (" + statut + ")";
    }
}
