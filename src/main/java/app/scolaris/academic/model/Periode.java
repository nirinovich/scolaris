package app.scolaris.academic.model;

public class Periode {
    public enum Type { TRIMESTRE, SEMESTRE }

    private int id;
    private int anneeScolaireId;
    private String libelle;
    private Type type;
    private int ordre;

    public Periode() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getAnneeScolaireId() { return anneeScolaireId; }
    public void setAnneeScolaireId(int anneeScolaireId) { this.anneeScolaireId = anneeScolaireId; }
    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }
    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }
    public int getOrdre() { return ordre; }
    public void setOrdre(int ordre) { this.ordre = ordre; }

    @Override
    public String toString() { return libelle; }
}
