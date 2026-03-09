package app.scolaris.student.model;

import java.time.LocalDate;

public class Inscription {
    private int id;
    private int eleveId;
    private int classeId;
    private int anneeScolaireId;
    private LocalDate dateInscription;
    private LocalDate dateTransfert;
    private boolean actif;

    // Transient display fields (not persisted)
    private String eleveNom;
    private String classeLibelle;

    public Inscription() {
        this.actif = true;
        this.dateInscription = LocalDate.now();
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getEleveId() { return eleveId; }
    public void setEleveId(int eleveId) { this.eleveId = eleveId; }
    public int getClasseId() { return classeId; }
    public void setClasseId(int classeId) { this.classeId = classeId; }
    public int getAnneeScolaireId() { return anneeScolaireId; }
    public void setAnneeScolaireId(int anneeScolaireId) { this.anneeScolaireId = anneeScolaireId; }
    public LocalDate getDateInscription() { return dateInscription; }
    public void setDateInscription(LocalDate dateInscription) { this.dateInscription = dateInscription; }
    public LocalDate getDateTransfert() { return dateTransfert; }
    public void setDateTransfert(LocalDate dateTransfert) { this.dateTransfert = dateTransfert; }
    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }
    public String getEleveNom() { return eleveNom; }
    public void setEleveNom(String eleveNom) { this.eleveNom = eleveNom; }
    public String getClasseLibelle() { return classeLibelle; }
    public void setClasseLibelle(String classeLibelle) { this.classeLibelle = classeLibelle; }
}
