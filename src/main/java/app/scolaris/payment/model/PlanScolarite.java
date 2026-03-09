package app.scolaris.payment.model;

import java.math.BigDecimal;

public class PlanScolarite {

    public enum Statut { ACTIF, EXONERE }

    private int id;
    private int inscriptionId;
    private BigDecimal montantTotal;
    private Statut statut = Statut.ACTIF;
    private String noteExoneration;

    // Transient display fields
    private String eleveNom;
    private String classeLibelle;

    public PlanScolarite() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getInscriptionId() { return inscriptionId; }
    public void setInscriptionId(int inscriptionId) { this.inscriptionId = inscriptionId; }

    public BigDecimal getMontantTotal() { return montantTotal; }
    public void setMontantTotal(BigDecimal montantTotal) { this.montantTotal = montantTotal; }

    public Statut getStatut() { return statut; }
    public void setStatut(Statut statut) { this.statut = statut; }

    public String getNoteExoneration() { return noteExoneration; }
    public void setNoteExoneration(String noteExoneration) { this.noteExoneration = noteExoneration; }

    public String getEleveNom() { return eleveNom; }
    public void setEleveNom(String eleveNom) { this.eleveNom = eleveNom; }

    public String getClasseLibelle() { return classeLibelle; }
    public void setClasseLibelle(String classeLibelle) { this.classeLibelle = classeLibelle; }

    @Override
    public String toString() {
        return "Plan #" + id + " — " + montantTotal + " (" + statut + ")";
    }
}
