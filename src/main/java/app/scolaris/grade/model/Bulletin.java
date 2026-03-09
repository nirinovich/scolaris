package app.scolaris.grade.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Computed DTO representing a student's bulletin for a specific period.
 * Not persisted — built on-the-fly from grades data.
 */
public class Bulletin {
    private int eleveId;
    private String eleveNom;
    private int periodeId;
    private String periodeLibelle;
    private String classeLibelle;
    private List<LigneNote> lignes = new ArrayList<>();
    private BigDecimal moyennePonderee;
    private int rang;
    private int totalEleves;

    public int getEleveId() { return eleveId; }
    public void setEleveId(int eleveId) { this.eleveId = eleveId; }

    public String getEleveNom() { return eleveNom; }
    public void setEleveNom(String eleveNom) { this.eleveNom = eleveNom; }

    public int getPeriodeId() { return periodeId; }
    public void setPeriodeId(int periodeId) { this.periodeId = periodeId; }

    public String getPeriodeLibelle() { return periodeLibelle; }
    public void setPeriodeLibelle(String periodeLibelle) { this.periodeLibelle = periodeLibelle; }

    public String getClasseLibelle() { return classeLibelle; }
    public void setClasseLibelle(String classeLibelle) { this.classeLibelle = classeLibelle; }

    public List<LigneNote> getLignes() { return lignes; }
    public void setLignes(List<LigneNote> lignes) { this.lignes = lignes; }

    public BigDecimal getMoyennePonderee() { return moyennePonderee; }
    public void setMoyennePonderee(BigDecimal moyennePonderee) { this.moyennePonderee = moyennePonderee; }

    public int getRang() { return rang; }
    public void setRang(int rang) { this.rang = rang; }

    public int getTotalEleves() { return totalEleves; }
    public void setTotalEleves(int totalEleves) { this.totalEleves = totalEleves; }

    /**
     * A single line in the bulletin: one subject's grade info.
     */
    public static class LigneNote {
        private String matiereNom;
        private double coefficient;
        private BigDecimal note;
        private BigDecimal moyenneClasse;

        public LigneNote() {}

        public LigneNote(String matiereNom, double coefficient, BigDecimal note, BigDecimal moyenneClasse) {
            this.matiereNom = matiereNom;
            this.coefficient = coefficient;
            this.note = note;
            this.moyenneClasse = moyenneClasse;
        }

        public String getMatiereNom() { return matiereNom; }
        public void setMatiereNom(String matiereNom) { this.matiereNom = matiereNom; }

        public double getCoefficient() { return coefficient; }
        public void setCoefficient(double coefficient) { this.coefficient = coefficient; }

        public BigDecimal getNote() { return note; }
        public void setNote(BigDecimal note) { this.note = note; }

        public BigDecimal getMoyenneClasse() { return moyenneClasse; }
        public void setMoyenneClasse(BigDecimal moyenneClasse) { this.moyenneClasse = moyenneClasse; }
    }
}
