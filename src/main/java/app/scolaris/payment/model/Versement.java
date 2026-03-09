package app.scolaris.payment.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Versement {

    public enum MethodePaiement { ESPECES, CHEQUE, VIREMENT, MOBILE }

    private int id;

    @Min(value = 1, message = "L'échéance est obligatoire")
    private int echeanceId;

    @NotNull(message = "Le montant est obligatoire")
    @DecimalMin(value = "0.01", message = "Le montant doit être supérieur à 0")
    private BigDecimal montant;

    @NotNull(message = "La date de versement est obligatoire")
    private LocalDate dateVersement;

    @NotNull(message = "La méthode de paiement est obligatoire")
    private MethodePaiement methodePaiement = MethodePaiement.ESPECES;

    public Versement() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getEcheanceId() { return echeanceId; }
    public void setEcheanceId(int echeanceId) { this.echeanceId = echeanceId; }

    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal montant) { this.montant = montant; }

    public LocalDate getDateVersement() { return dateVersement; }
    public void setDateVersement(LocalDate dateVersement) { this.dateVersement = dateVersement; }

    public MethodePaiement getMethodePaiement() { return methodePaiement; }
    public void setMethodePaiement(MethodePaiement methodePaiement) { this.methodePaiement = methodePaiement; }

    @Override
    public String toString() {
        return montant + " le " + dateVersement + " (" + methodePaiement + ")";
    }
}
